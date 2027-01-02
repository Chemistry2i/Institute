import { useEffect, useRef, useState, type ButtonHTMLAttributes, type HTMLAttributes, type ReactNode } from 'react'
import { createPortal } from 'react-dom'
import { ArrowDown, ArrowUp, ArrowUpDown, ChevronDown, ChevronLeft, ChevronRight, CircleAlert, Download, Inbox, LoaderCircle, MoreHorizontal, Search, X, type LucideIcon } from 'lucide-react'
import { confirmAction } from '../../lib/alerts'

export function Button({ className, variant = 'primary', size = 'md', exportFormat, loading = false, loadingLabel = 'Loading', disabled, children, ...props }: ButtonHTMLAttributes<HTMLButtonElement> & { variant?: 'primary' | 'outline' | 'ghost' | 'soft' | 'danger'; size?: 'sm' | 'md'; exportFormat?: 'csv' | 'json' | 'pdf' | 'excel' | 'other'; loading?: boolean; loadingLabel?: string }) {
  return <button className={cn('ui-button', `ui-button-${variant}`, `ui-button-${size}`, exportFormat && `ui-button-export ui-button-export-${exportFormat}`, className)} disabled={disabled || loading} aria-busy={loading || undefined} {...props}>
    {loading && <LoadingSpinner size="sm" label={loadingLabel} />}
    {children}
  </button>
}

export function Card({ className, ...props }: HTMLAttributes<HTMLDivElement>) {
  return <div className={cn('ui-card', className)} {...props} />
}

export function Badge({ children, tone = 'neutral', className }: { children: ReactNode; tone?: 'neutral' | 'success' | 'warning' | 'danger' | 'info' | 'purple'; className?: string }) {
  return <span className={cn('ui-badge', `ui-badge-${tone}`, className)}>{children}</span>
}

export function KpiCard({ label, value, detail, icon: Icon, tone, change, changeDirection = 'neutral', changeContext, className, onClick, active }: {
  label: string
  value: string
  detail: string
  icon: LucideIcon
  tone: 'blue' | 'teal' | 'purple' | 'amber'
  change?: string
  changeDirection?: 'up' | 'down' | 'neutral'
  changeContext?: string
  className?: string
  onClick?: () => void
  active?: boolean
}) {
  const ChangeIcon = changeDirection === 'up' ? ArrowUp : changeDirection === 'down' ? ArrowDown : ArrowUpDown
  const changeLabel = `${changeDirection === 'up' ? 'Increase' : changeDirection === 'down' ? 'Decrease' : 'Change'}${changeContext ? ` ${changeContext}` : ''}: ${change ?? ''}`
  const content = <>
    <div className="stat-card-heading">
      <div className="stat-label">{label}</div>
      <div className="stat-card-aside">
        <div className={`stat-icon stat-icon-${tone}`}><Icon size={18} /></div>
      </div>
    </div>
    <div className="stat-value-row"><strong>{value}</strong>
    {change && <span className={`stat-change stat-change-${changeDirection}`} title={changeLabel} aria-label={changeLabel}><ChangeIcon size={13} aria-hidden="true" />{change}</span>}
    </div>
    <div className="stat-detail">{detail}</div>
  </>
  if (onClick) {
    return <button
      type="button"
      onClick={onClick}
      aria-pressed={active}
      className={cn('ui-card', 'stat-card', 'kpi-card', `kpi-card-${tone}`, 'kpi-card-interactive', active && 'kpi-card-active', className)}
    >
      {content}
    </button>
  }
  return <Card className={cn('stat-card', 'kpi-card', `kpi-card-${tone}`, className)}>
    {content}
  </Card>
}

export function ToolbarSearch({
  value,
  onChange,
  placeholder = 'Search…',
  ariaLabel,
  className,
}: {
  value: string
  onChange: (value: string) => void
  placeholder?: string
  ariaLabel?: string
  className?: string
}) {
  return <label className={cn('toolbar-search', className)}>
    <Search size={15} aria-hidden="true" />
    <input
      type="search"
      value={value}
      onChange={(event) => onChange(event.target.value)}
      placeholder={placeholder}
      aria-label={ariaLabel ?? placeholder}
    />
    {value && <button
      type="button"
      className="toolbar-search-clear"
      aria-label="Clear search"
      title="Clear search"
      onClick={() => onChange('')}
    ><X size={13} aria-hidden="true" /></button>}
  </label>
}

export function MultiSelectPicker({
  label,
  value,
  options,
  onChange,
  placeholder = 'Select subjects',
  searchPlaceholder = 'Search subjects',
}: {
  label: string
  value: string[]
  options: readonly string[]
  onChange: (value: string[]) => void
  placeholder?: string
  searchPlaceholder?: string
}) {
  const [open, setOpen] = useState(false)
  const [search, setSearch] = useState('')
  const pickerRef = useRef<HTMLDivElement>(null)

  useEffect(() => {
    if (!open) return
    const onDown = (event: PointerEvent) => {
      if (event.target instanceof Node && !pickerRef.current?.contains(event.target)) setOpen(false)
    }
    const onKey = (event: KeyboardEvent) => {
      if (event.key === 'Escape') setOpen(false)
    }
    document.addEventListener('pointerdown', onDown)
    document.addEventListener('keydown', onKey)
    return () => {
      document.removeEventListener('pointerdown', onDown)
      document.removeEventListener('keydown', onKey)
    }
  }, [open])

  const filteredOptions = options.filter((option) =>
    option.toLowerCase().includes(search.trim().toLowerCase()),
  )
  const toggle = (option: string) => {
    onChange(value.includes(option)
      ? value.filter((selected) => selected !== option)
      : [...value, option])
  }

  return <div className="ui-multi-select" ref={pickerRef}>
    <span className="ui-multi-select-label">{label}</span>
    <button
      type="button"
      className={cn('ui-multi-select-trigger', open && 'is-open')}
      aria-expanded={open}
      onClick={() => setOpen((current) => !current)}
    >
      <span>{value.length ? `${value.length} selected` : placeholder}</span>
      <ChevronDown size={15} aria-hidden="true" />
    </button>
    {value.length > 0 && <div className="ui-multi-select-chips" aria-label={`${label} selections`}>
      {value.map((selected) => <button
        type="button"
        className="ui-multi-select-chip"
        key={selected}
        title={`Remove ${selected}`}
        onClick={() => toggle(selected)}
      >
        <span>{selected}</span>
        <X size={12} aria-hidden="true" />
      </button>)}
    </div>}
    {open && <div className="ui-multi-select-panel" role="group" aria-label={`${label} options`}>
      <label className="ui-multi-select-search">
        <Search size={14} aria-hidden="true" />
        <input
          type="search"
          value={search}
          onChange={(event) => setSearch(event.target.value)}
          placeholder={searchPlaceholder}
          aria-label={searchPlaceholder}
          autoFocus
        />
      </label>
      <div className="ui-multi-select-options">
        {filteredOptions.map((option) => <label className="ui-multi-select-option" key={option}>
          <input
            type="checkbox"
            checked={value.includes(option)}
            onChange={() => toggle(option)}
          />
          <span>{option}</span>
        </label>)}
        {filteredOptions.length === 0 && <div className="ui-multi-select-empty">No subjects found</div>}
      </div>
      {value.length > 0 && <button type="button" className="ui-multi-select-clear" onClick={() => onChange([])}>Clear selection</button>}
    </div>}
  </div>
}

export function ExportMenu({
  label = 'Export',
  disabled = false,
  loading = false,
  onExport,
  additionalOptions = [],
}: {
  label?: string
  disabled?: boolean
  loading?: boolean
  onExport: (format: 'csv' | 'json') => void
  additionalOptions?: readonly { label: string; onSelect: () => void }[]
}) {
  const [open, setOpen] = useState(false)
  const menuRef = useRef<HTMLDivElement>(null)

  useEffect(() => {
    if (!open) return
    const onDown = (event: PointerEvent) => {
      if (event.target instanceof Node && !menuRef.current?.contains(event.target)) setOpen(false)
    }
    const onKey = (event: KeyboardEvent) => {
      if (event.key === 'Escape') setOpen(false)
    }
    document.addEventListener('pointerdown', onDown)
    document.addEventListener('keydown', onKey)
    return () => {
      document.removeEventListener('pointerdown', onDown)
      document.removeEventListener('keydown', onKey)
    }
  }, [open])

  return <div className="ui-export-menu" ref={menuRef}>
    <Button
      type="button"
      variant="outline"
      size="sm"
      disabled={disabled || loading}
      aria-haspopup="menu"
      aria-expanded={open}
      onClick={() => setOpen((value) => !value)}
    >
      <Download size={14} />
      {loading ? 'Exporting…' : label}
      <ChevronDown size={13} aria-hidden="true" />
    </Button>
    {open && <div className="ui-export-dropdown" role="menu">
      <button type="button" role="menuitem" onClick={() => { setOpen(false); onExport('csv') }}>Export as CSV</button>
      <button type="button" role="menuitem" onClick={() => { setOpen(false); onExport('json') }}>Export as JSON</button>
      {additionalOptions.map((option) => <button type="button" role="menuitem" key={option.label} onClick={() => { setOpen(false); option.onSelect() }}>{option.label}</button>)}
    </div>}
  </div>
}

export function LoadingSpinner({ label = 'Loading', size = 'md' }: { label?: string; size?: 'sm' | 'md' | 'lg' }) {
  return <span className={`loading-spinner loading-spinner-${size}`} role="status" aria-label={label}>
    <LoaderCircle aria-hidden="true" />
  </span>
}

export function Skeleton({ className, ...props }: HTMLAttributes<HTMLSpanElement>) {
  return <span className={cn('skeleton', className)} aria-hidden="true" {...props} />
}

export function KpiSkeleton() {
  return <Card className="stat-card kpi-card kpi-skeleton" aria-hidden="true">
    <div className="stat-card-heading"><Skeleton className="skeleton-label" /><Skeleton className="skeleton-icon" /></div>
    <Skeleton className="skeleton-value" />
    <Skeleton className="skeleton-detail" />
  </Card>
}

export function OverviewSkeleton({ label }: { label: string }) {
  return <div className="overview-loading-skeleton" role="status" aria-label={label} aria-busy="true">
    <div className="stats-grid module-kpi-strip">
      {Array.from({ length: 4 }, (_, index) => <KpiSkeleton key={index} />)}
    </div>
    <div className="overview-loading-panels">
      {Array.from({ length: 2 }, (_, index) => <Card className="overview-loading-panel" key={index} aria-hidden="true">
        <Skeleton className="overview-loading-heading" />
        <Skeleton className="overview-loading-line" />
        <Skeleton className="overview-loading-line" />
        <Skeleton className="overview-loading-line overview-loading-line-short" />
      </Card>)}
    </div>
  </div>
}

export function TableSkeleton({ rows = 5, columns = 5, label = 'Loading records' }: { rows?: number; columns?: number; label?: string }) {
  return <div className="table-responsive skeleton-table-wrap" aria-busy="true" aria-label={label} tabIndex={0}>
    <table className="data-table skeleton-table" aria-hidden="true">
      <thead><tr>{Array.from({ length: columns }, (_, index) => <th key={index}><Skeleton className="skeleton-table-head" /></th>)}</tr></thead>
      <tbody>{Array.from({ length: rows }, (_, row) => <tr key={row}>{Array.from({ length: columns }, (_, column) => <td key={column}><Skeleton className={`skeleton-table-cell skeleton-table-cell-${column % 3}`} /></td>)}</tr>)}</tbody>
    </table>
    <div className="skeleton-loading-label" role="status">{label}</div>
  </div>
}

export function ContentSkeleton({ label, compact = false, className }: { label: string; compact?: boolean; className?: string }) {
  return <div className={cn('content-loading-skeleton', compact && 'content-loading-skeleton-compact', className)}
    role="status" aria-label={label} aria-busy="true">
    {compact ? <Skeleton className="content-loading-skeleton-compact-line" /> : <>
      <Skeleton className="content-loading-skeleton-heading" />
      <Skeleton className="content-loading-skeleton-line" />
      <Skeleton className="content-loading-skeleton-line content-loading-skeleton-line-short" />
    </>}
  </div>
}

export type TableSortDirection = 'ascending' | 'descending'

export function SortableTableHeader({ label, sortKey, activeSortKey, direction, onSort, className }: {
  label: string
  sortKey: string
  activeSortKey: string
  direction: TableSortDirection
  onSort: (key: string) => void
  className?: string
}) {
  const active = sortKey === activeSortKey
  const SortIcon = active ? direction === 'ascending' ? ArrowUp : ArrowDown : ArrowUpDown
  return <th scope="col" aria-sort={active ? direction : 'none'} className={className}>
    <button type="button" className="table-sort-button" onClick={() => onSort(sortKey)}>
      <span>{label}</span><SortIcon size={13} aria-hidden="true" />
    </button>
  </th>
}

export function sortTableRows<T>(rows: T[], valueFor: (row: T) => string | number | null | undefined, direction: TableSortDirection) {
  const collator = new Intl.Collator(undefined, { numeric: true, sensitivity: 'base' })
  return [...rows].sort((left, right) => {
    const leftValue = valueFor(left)
    const rightValue = valueFor(right)
    let result: number
    if (typeof leftValue === 'number' && typeof rightValue === 'number') {
      result = leftValue - rightValue
    } else if (typeof leftValue === 'string' && typeof rightValue === 'string'
      && /^\d{4}-\d{2}-\d{2}(?:$|T|\s)/.test(leftValue)
      && /^\d{4}-\d{2}-\d{2}(?:$|T|\s)/.test(rightValue)) {
      const leftDate = Date.parse(leftValue)
      const rightDate = Date.parse(rightValue)
      result = Number.isFinite(leftDate) && Number.isFinite(rightDate)
        ? leftDate - rightDate
        : collator.compare(leftValue, rightValue)
    } else {
      result = collator.compare(String(leftValue ?? ''), String(rightValue ?? ''))
    }
    return direction === 'ascending' ? result : -result
  })
}

export function TablePagination({ page, pageSize, total, pageCountOverride, rangeLabel, onPageChange, onPageSizeChange, pageSizeOptions = [10, 25, 50, 100], label = 'Table pages' }: {
  page: number
  pageSize: number
  total: number
  pageCountOverride?: number
  rangeLabel?: string
  onPageChange: (page: number) => void
  onPageSizeChange?: (pageSize: number) => void
  pageSizeOptions?: number[]
  label?: string
}) {
  const pageCount = Math.max(1, pageCountOverride ?? Math.ceil(total / pageSize))
  const currentPage = Math.min(page, pageCount - 1)
  const start = total === 0 ? 0 : currentPage * pageSize + 1
  const end = Math.min((currentPage + 1) * pageSize, total)
  return <div className="table-footer">
    <span aria-live="polite">{rangeLabel ?? `Showing ${start}–${end} of ${total} matching`}</span>
    <div className="table-footer-controls">
      {onPageSizeChange && <label className="table-page-size"><span>Rows per page</span><select value={pageSize} onChange={(event) => onPageSizeChange(Number(event.target.value))} aria-label="Rows per page">
        {pageSizeOptions.map((option) => <option key={option} value={option}>{option}</option>)}
      </select></label>}
      <nav className="pagination" aria-label={label}>
        <button type="button" aria-label="Previous page" disabled={currentPage === 0} onClick={() => onPageChange(Math.max(0, currentPage - 1))}><ChevronLeft size={15} /></button>
        <span aria-live="polite">Page {currentPage + 1} of {pageCount}</span>
        <button type="button" aria-label="Next page" disabled={currentPage >= pageCount - 1} onClick={() => onPageChange(Math.min(pageCount - 1, currentPage + 1))}><ChevronRight size={15} /></button>
      </nav>
    </div>
  </div>
}

export function CursorPagination({ page, pageSize, hasNext, onPrevious, onNext, onPageSizeChange, pageSizeOptions = [10, 25, 50, 100], label = 'Result pages' }: {
  page: number
  pageSize: number
  hasNext: boolean
  onPrevious: () => void
  onNext: () => void
  onPageSizeChange?: (pageSize: number) => void
  pageSizeOptions?: number[]
  label?: string
}) {
  return <div className="table-footer">
    <span aria-live="polite">Page {page + 1}{hasNext ? ' · more results available' : ''}</span>
    <div className="table-footer-controls">
      {onPageSizeChange && <label className="table-page-size"><span>Rows per page</span><select value={pageSize} onChange={(event) => onPageSizeChange(Number(event.target.value))} aria-label="Rows per page">
        {pageSizeOptions.map((option) => <option key={option} value={option}>{option}</option>)}
      </select></label>}
      <nav className="pagination" aria-label={label}>
        <button type="button" aria-label="Previous page" disabled={page === 0} onClick={onPrevious}><ChevronLeft size={15} /></button>
        <span aria-live="polite">Page {page + 1}</span>
        <button type="button" aria-label="Next page" disabled={!hasNext} onClick={onNext}><ChevronRight size={15} /></button>
      </nav>
    </div>
  </div>
}

export function EmptyState({ title, description, actionLabel = 'Refresh', onAction, icon: Icon = Search }: { title: string; description: string; actionLabel?: string; onAction?: () => void; icon?: LucideIcon }) {
  return <Card className="empty-state-panel">
    <div className="empty-state-icon"><Icon size={20} aria-hidden="true" /></div>
    <h3>{title}</h3>
    <p>{description}</p>
    {onAction && <Button variant="outline" size="sm" onClick={onAction}>{actionLabel}</Button>}
  </Card>
}

export function EmptyNotice({ children, className }: { children: ReactNode; className?: string }) {
  return <div className={cn('empty-notice', className)}>
    <span className="empty-notice-icon" aria-hidden="true"><Inbox size={19} /></span>
    <p>{children}</p>
  </div>
}

export function TableEmptyRow({ colSpan, message, description, actionLabel, onAction }: { colSpan: number; message: string; description?: string; actionLabel?: string; onAction?: () => void }) {
  return <tr className="table-empty-row">
    <td className="table-empty-cell" colSpan={colSpan}>
      <div className="table-empty-state">
        <span className="table-empty-state-icon" aria-hidden="true"><Inbox size={18} /></span>
        <strong>{message}</strong>
        {description && <span>{description}</span>}
        {onAction && <Button type="button" variant="ghost" size="sm" onClick={onAction}>{actionLabel ?? 'Clear filters'}</Button>}
      </div>
    </td>
  </tr>
}

export type TableRowAction = {
  label: string
  title?: string
  icon: LucideIcon
  onClick: () => void
  confirmMessage?: string
  disabled?: boolean
  tone?: 'success' | 'warning' | 'danger' | 'info'
}

export function RowActionsMenu({ label = 'More actions', icon: TriggerIcon = MoreHorizontal, actions }: {
  label?: string
  icon?: LucideIcon
  actions: TableRowAction[]
}) {
  const [open, setOpen] = useState(false)
  const [position, setPosition] = useState<{ top: number; left: number } | null>(null)
  const triggerRef = useRef<HTMLButtonElement>(null)
  const menuRef = useRef<HTMLDivElement>(null)

  useEffect(() => {
    if (!open) return
    const update = () => {
      const rect = triggerRef.current?.getBoundingClientRect()
      if (!rect) return
      const next = { top: rect.bottom + 6, left: Math.max(8, rect.right - 210) }
      setPosition((prev) => (prev && prev.top === next.top && prev.left === next.left ? prev : next))
    }
    update()
    const onDown = (event: PointerEvent) => {
      if (event.target instanceof Node && !menuRef.current?.contains(event.target) && !triggerRef.current?.contains(event.target)) setOpen(false)
    }
    const onKey = (event: KeyboardEvent) => {
      if (event.key === 'Escape') setOpen(false)
    }
    document.addEventListener('pointerdown', onDown)
    document.addEventListener('keydown', onKey)
    document.addEventListener('scroll', update, true)
    window.addEventListener('resize', update)
    return () => {
      document.removeEventListener('pointerdown', onDown)
      document.removeEventListener('keydown', onKey)
      document.removeEventListener('scroll', update, true)
      window.removeEventListener('resize', update)
    }
  }, [open])

  const run = (action: TableRowAction) => {
    setOpen(false)
    if (action.confirmMessage) {
      void confirmAction({ title: action.label, text: action.confirmMessage, confirmText: 'Continue', tone: action.tone === 'danger' ? 'danger' : 'warning' }).then((ok) => { if (ok) action.onClick() })
      return
    }
    action.onClick()
  }

  return <div className="ui-row-actions-menu">
    <button
      ref={triggerRef}
      type="button"
      className="ui-button ui-button-outline ui-button-sm table-row-icon-action ui-row-actions-trigger"
      aria-haspopup="menu"
      aria-expanded={open}
      aria-label={label}
      title={label}
      data-tooltip={label}
      onClick={() => setOpen((value) => !value)}
    ><TriggerIcon size={15} aria-hidden="true" /></button>
    {open && typeof document !== 'undefined' && createPortal(
      <div className="ui-row-actions-dropdown" ref={menuRef} role="menu" style={{ position: 'fixed', top: position?.top ?? 0, left: position?.left ?? 0 }}>
        {actions.map((action) => <button
          key={action.label}
          type="button"
          role="menuitem"
          className={action.tone ? `ui-row-actions-dropdown-item ui-row-actions-dropdown-${action.tone}` : undefined}
          disabled={action.disabled}
          onClick={() => run(action)}
        ><action.icon size={14} aria-hidden="true" /><span>{action.label}</span></button>)}
      </div>,
      document.body,
    )}
  </div>
}

export function TableRowActions({ actions, className }: { actions: TableRowAction[]; className?: string }) {
  return <div className={cn('table-row-icon-actions', className)}>
    {actions.map(({ label, title, icon: Icon, onClick, confirmMessage, disabled, tone }) => <Button
      key={label}
      type="button"
      variant="outline"
      size="sm"
      className={cn('table-row-icon-action', tone && `table-row-icon-action-${tone}`)}
      title={title ?? label}
      data-tooltip={title ?? label}
      aria-label={label}
      disabled={disabled}
      onClick={() => {
        if (confirmMessage) {
          void confirmAction({ title: label, text: confirmMessage, confirmText: 'Continue', tone: tone === 'danger' ? 'danger' : 'warning' }).then((ok) => {
            if (ok) onClick()
          })
          return
        }
        onClick()
      }}
    ><Icon size={15} aria-hidden="true" /></Button>)}
  </div>
}

export function ErrorState({ title, description, onRetry }: { title: string; description: string; onRetry?: () => void }) {
  return <Card className="error-state-panel" role="alert" aria-live="assertive">
    <div className="error-state-icon"><CircleAlert size={20} aria-hidden="true" /></div>
    <h3>{title}</h3>
    <p>{description}</p>
    {onRetry && <Button variant="outline" size="sm" onClick={onRetry}>Retry</Button>}
  </Card>
}

export function cn(...classes: Array<string | false | null | undefined>) {
  return classes.filter(Boolean).join(' ')
}
