import type { ButtonHTMLAttributes, HTMLAttributes, ReactNode } from 'react'
import { ArrowDown, ArrowUp, ArrowUpDown, ChevronLeft, ChevronRight, LoaderCircle, Search, TrendingUp, type LucideIcon } from 'lucide-react'

export function Button({ className, variant = 'primary', size = 'md', loading = false, loadingLabel = 'Loading', disabled, children, ...props }: ButtonHTMLAttributes<HTMLButtonElement> & { variant?: 'primary' | 'outline' | 'ghost' | 'soft' | 'danger'; size?: 'sm' | 'md'; loading?: boolean; loadingLabel?: string }) {
  return <button className={cn('ui-button', `ui-button-${variant}`, `ui-button-${size}`, className)} disabled={disabled || loading} aria-busy={loading || undefined} {...props}>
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

export function KpiCard({ label, value, detail, icon: Icon, tone, change, className }: {
  label: string
  value: string
  detail: string
  icon: LucideIcon
  tone: 'blue' | 'teal' | 'purple' | 'amber'
  change?: string
  className?: string
}) {
  return <Card className={cn('stat-card', 'kpi-card', `kpi-card-${tone}`, className)}>
    <div className={`stat-icon stat-icon-${tone}`}><Icon size={19} /></div>
    <div className="stat-label">{label}</div>
    <div className="stat-value-row"><strong>{value}</strong>{change && <span className="stat-change"><TrendingUp size={13} /> {change}</span>}</div>
    <div className="stat-detail">{detail}</div>
  </Card>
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
    <Skeleton className="skeleton-icon" />
    <Skeleton className="skeleton-label" />
    <Skeleton className="skeleton-value" />
    <Skeleton className="skeleton-detail" />
  </Card>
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
    const result = collator.compare(String(valueFor(left) ?? ''), String(valueFor(right) ?? ''))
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
    <span>{rangeLabel ?? `Showing ${start}–${end} of ${total}`}</span>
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

export function EmptyState({ title, description, actionLabel = 'Refresh', onAction }: { title: string; description: string; actionLabel?: string; onAction?: () => void }) {
  return <Card className="empty-state-panel">
    <div className="empty-state-icon"><Search size={18} /></div>
    <h3>{title}</h3>
    <p>{description}</p>
    {onAction && <Button variant="outline" size="sm" onClick={onAction}>{actionLabel}</Button>}
  </Card>
}

export function TableEmptyRow({ colSpan, message, description, actionLabel, onAction }: { colSpan: number; message: string; description?: string; actionLabel?: string; onAction?: () => void }) {
  return <tr className="table-empty-row">
    <td className="table-empty-cell" colSpan={colSpan}>
      <div className="table-empty-state">
        <strong>{message}</strong>
        {description && <span>{description}</span>}
        {onAction && <Button type="button" variant="ghost" size="sm" onClick={onAction}>{actionLabel ?? 'Clear filters'}</Button>}
      </div>
    </td>
  </tr>
}

export function ErrorState({ title, description, onRetry }: { title: string; description: string; onRetry?: () => void }) {
  return <Card className="error-state-panel">
    <div className="error-state-icon"><LoaderCircle size={18} /></div>
    <h3>{title}</h3>
    <p>{description}</p>
    {onRetry && <Button variant="outline" size="sm" onClick={onRetry}>Retry</Button>}
  </Card>
}

export function cn(...classes: Array<string | false | null | undefined>) {
  return classes.filter(Boolean).join(' ')
}
