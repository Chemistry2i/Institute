import { useEffect, useMemo, useState } from 'react'
import { Link, useLocation } from 'react-router-dom'
import Papa from 'papaparse'
import * as XLSX from 'xlsx'
import toast from 'react-hot-toast'
import { ArrowDownToLine, Ban, BookOpen, CheckCircle2, FilePlus2, FileText, Library, Printer, RefreshCw, RotateCcw, Search, Settings2, ShieldCheck } from 'lucide-react'
import { admissionsApi, type ApiDigitalLoan, type ApiDocumentTemplate, type ApiDocumentTemplatePayload, type ApiDocumentVerification, type ApiIssuedDocument, type ApiLibraryCatalogue, type ApiLibraryClearance, type ApiLibraryCopy, type ApiLibraryLoan, type ApiLibraryPolicy, type ApiLibraryReservation, type ApiLibrarySummary, type ApiPage, type ApiRepositoryItem } from '../../admissions-api'
import { downloadCsv, normalizeExportCell } from '../../csv'
import { promptInput } from '../../lib/alerts'
import { maskDatabaseId } from '../../lib/formatters'
import { Badge, Button, Card, EmptyNotice, ErrorState, KpiCard, OverviewSkeleton, SortableTableHeader, TableEmptyRow, TablePagination, TableRowActions, TableSkeleton, ToolbarSearch, sortTableRows, type TableSortDirection } from '../shared/ui'
import { useAppContext } from '../../app-context'
import { ModalShell } from '../shared/ModuleWorkspace'
import { ImportFilePicker, type ImportProgress } from '../shared/ImportFilePicker'
import { ModuleAnalyticsPanel } from '../shared/ModuleAnalyticsPanel'

const defaultPageSize = 25
const libraryTabs = [
  { label: 'Overview', href: '/library', icon: Library },
  { label: 'Catalogue', href: '/library/catalogue', icon: BookOpen },
  { label: 'Circulation', href: '/library/circulation', icon: RefreshCw },
  { label: 'Overdue & fines', href: '/library/overdue', icon: FileText },
  { label: 'Clearances', href: '/library/clearances', icon: ShieldCheck },
  { label: 'Policy', href: '/library/policy', icon: Settings2 },
]

export function LiveLibrary() {
  const { pathname } = useLocation()
  const [summary, setSummary] = useState<ApiLibrarySummary | null>(null)
  const [error, setError] = useState('')
  const [refreshKey, setRefreshKey] = useState(0)
  useEffect(() => {
    if (pathname !== '/library' && pathname !== '/library/') return
    void admissionsApi.librarySummary().then((data) => { setSummary(data); setError('') }).catch((reason: unknown) => setError(messageOf(reason)))
  }, [pathname, refreshKey])

  const activeTab = pathname === '/library/overdue' ? '/library/circulation' : pathname
  const isOverview = pathname === '/library' || pathname === '/library/'
  return <section className="live-library-page">
    <header className="live-module-heading live-module-heading-actions-only">
      <Button variant="outline" onClick={() => { setError(''); setRefreshKey((value) => value + 1) }}><RefreshCw size={15} /> Refresh</Button>
    </header>
    <nav className="live-module-tabs" aria-label="Library workflows">
      {libraryTabs.map(({ label, href, icon: Icon }) => <Link key={href} to={href} className={activeTab === href ? 'live-module-tab active' : 'live-module-tab'}><Icon size={15} />{label}</Link>)}
      <Link to="/administration/document-templates" className="live-module-tab"><FileText size={15} />Official documents</Link>
    </nav>
    {isOverview && error ? <ErrorState title="Could not load library summary" description={error} onRetry={() => setRefreshKey((value) => value + 1)} /> :
      pathname === '/library/catalogue' ? <CataloguePage /> :
        pathname === '/library/circulation' || pathname === '/library/overdue' ? <CirculationPage overdueOnly={pathname === '/library/overdue'} /> :
          pathname === '/library/clearances' ? <ClearancesPage /> :
            pathname === '/library/policy' ? <LibraryPolicyPage refreshKey={refreshKey} /> :
            <LibraryOverview summary={summary} refreshKey={refreshKey} />}
  </section>
}

function LibraryOverview({ summary, refreshKey }: { summary: ApiLibrarySummary | null; refreshKey: number }) {
  const [policy, setPolicy] = useState<ApiLibraryPolicy | null>(null)
  const [policyError, setPolicyError] = useState('')
  const [reservations, setReservations] = useState<ApiLibraryReservation[]>([])
  const [reservationTotal, setReservationTotal] = useState<number | null>(null)
  const [reservationError, setReservationError] = useState('')
  const [reservationLoading, setReservationLoading] = useState(true)
  useEffect(() => {
    void admissionsApi.libraryPolicy().then(setPolicy).catch((reason: unknown) => setPolicyError(messageOf(reason)))
  }, [refreshKey])
  useEffect(() => {
    setReservationLoading(true)
    setReservationError('')
    void admissionsApi.libraryReservations(0, 5, 'PENDING').then((data) => {
      setReservations(data.content)
      setReservationTotal(data.totalElements)
    }).catch((reason: unknown) => setReservationError(messageOf(reason)))
      .finally(() => setReservationLoading(false))
  }, [refreshKey])
  if (!summary) return <OverviewSkeleton label="Loading library overview" />
  const metrics = [
    { label: 'Catalogue titles', value: summary.catalogueTitles, detail: 'Bibliographic records', tone: 'blue' as const, icon: BookOpen },
    { label: 'Available copies', value: summary.availableCopies, detail: 'Ready for checkout', tone: 'teal' as const, icon: Library },
    { label: 'Active loans', value: summary.activeLoans, detail: 'Currently on loan', tone: 'purple' as const, icon: RefreshCw },
    { label: 'Overdue loans', value: summary.overdueLoans, detail: 'Require follow-up', tone: 'amber' as const, icon: ShieldCheck },
  ]
  return <div className="live-library-overview">
    <div className="stats-grid module-kpi-strip library-stat-grid">
      {metrics.map((metric) => <KpiCard key={metric.label} label={metric.label}
        value={`${metric.value}`} detail={metric.detail} tone={metric.tone} icon={metric.icon} />)}
      <KpiCard label="Pending reservations" value={reservationTotal === null ? '—' : `${reservationTotal}`}
        detail="Waiting for a copy to become available" tone="amber" icon={FilePlus2} />
    </div>
    {reservationError ? <ErrorState title="Could not load reservation queue" description={reservationError} /> :
      <Card className="module-table-card"><div className="table-card-head"><div><h4>Reservation queue</h4>
        <p>Pending requests, ordered by most recently submitted.</p></div><Link to="/library/circulation">Open circulation</Link></div>
        {reservationLoading ? <p>Loading reservation queue...</p> : reservations.length ? <div className="table-responsive"><table className="data-table">
          <thead><tr><th>Title</th><th>Student</th><th>Requested</th></tr></thead>
          <tbody>{reservations.map((reservation) => <tr key={reservation.id}>
            <td>{reservation.title}</td><td><strong>{reservation.studentName}</strong><small>{reservation.studentNumber}</small></td>
            <td>{new Date(reservation.requestedAt).toLocaleDateString()}</td>
          </tr>)}</tbody>
        </table></div> : <p>No pending reservations.</p>}
      </Card>}
    {policyError ? <ErrorState title="Could not load circulation policy" description={policyError} /> :
      policy && <Card className="library-notice"><BookOpen size={19} /><div><strong>Current circulation policy</strong><p>
        Loans last {policy.loanDays} days with up to {policy.maxRenewals} renewal(s). Ready holds expire after {policy.holdPickupHours} hours.
        {policy.finePerDay > 0 ? ` Overdue fines accrue at ${formatMoney(policy.finePerDay, policy.currency)} per day after ${policy.fineGraceDays} grace day(s).` : ' Monetary fines are disabled.'}
        {' '}<Link to="/library/policy">Manage policy</Link>
      </p></div></Card>}
    <ModuleAnalyticsPanel reportType="LIBRARY_CLEARANCE" requiredPermission="library.view" />
    <div className="live-library-shortcuts">{libraryTabs.slice(1).map(({ label, href, icon: Icon }) => <Link key={href} to={href}><Icon size={17} /><strong>{label}</strong><span>Open workflow →</span></Link>)}</div>
  </div>
}

function LibraryPolicyPage({ refreshKey }: { refreshKey: number }) {
  const [policy, setPolicy] = useState<ApiLibraryPolicy | null>(null)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  useEffect(() => {
    void admissionsApi.libraryPolicy().then((data) => { setPolicy(data); setError('') })
      .catch((reason: unknown) => setError(messageOf(reason)))
  }, [refreshKey])
  const updateNumber = (field: keyof Omit<ApiLibraryPolicy, 'currency' | 'updatedAt' | 'fineCap'>, value: string) => {
    setPolicy((current) => current ? { ...current, [field]: Number(value) } : current)
  }
  const submit = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!policy) return
    const payload = {
      loanDays: policy.loanDays,
      maxRenewals: policy.maxRenewals,
      holdPickupHours: policy.holdPickupHours,
      reservationExpiryDays: policy.reservationExpiryDays,
      dueReminderDays: policy.dueReminderDays,
      firstOverdueNoticeDays: policy.firstOverdueNoticeDays,
      secondOverdueNoticeDays: policy.secondOverdueNoticeDays,
      finalOverdueNoticeDays: policy.finalOverdueNoticeDays,
      fineGraceDays: policy.fineGraceDays,
      finePerDay: policy.finePerDay,
      fineCap: policy.fineCap,
    }
    setBusy(true)
    setError('')
    try {
      setPolicy(await admissionsApi.updateLibraryPolicy(payload))
      toast.success('Library policy saved.')
    } catch (reason) { setError(messageOf(reason)) } finally { setBusy(false) }
  }
  if (!policy && !error) return <OverviewSkeleton label="Loading library policy" />
  if (!policy) return <ErrorState title="Could not load library policy" description={error} />
  const numberField = (
    label: string,
    field: keyof Omit<ApiLibraryPolicy, 'currency' | 'updatedAt' | 'fineCap'>,
    min: number,
    max: number,
    suffix = '',
  ) => <label className="live-field" key={field}>{label}
    <input type="number" min={min} max={max} step="1" value={policy[field]}
      onChange={(event) => updateNumber(field, event.target.value)} required />
    {suffix && <small>{suffix}</small>}
  </label>
  return <Card className="live-form-card library-policy-card">
    <form onSubmit={submit}>
      <div className="live-form-heading"><div><strong>Circulation and fine policy</strong><p>These institution-wide rules apply to new checkouts and automated reminders.</p></div></div>
      {error && <ErrorState title="Could not save library policy" description={error} />}
      <div className="live-form-grid">
        {numberField('Loan period', 'loanDays', 1, 365, 'Days')}
        {numberField('Maximum renewals', 'maxRenewals', 0, 10)}
        {numberField('Hold pickup window', 'holdPickupHours', 1, 720, 'Hours')}
        {numberField('Reservation queue expiry', 'reservationExpiryDays', 1, 365, 'Days')}
        {numberField('Due reminder lead time', 'dueReminderDays', 0, 30, 'Days before due date')}
        {numberField('First overdue notice', 'firstOverdueNoticeDays', 1, 365, 'Days overdue')}
        {numberField('Second overdue notice', 'secondOverdueNoticeDays', 1, 365, 'Days overdue')}
        {numberField('Final overdue notice', 'finalOverdueNoticeDays', 1, 365, 'Days overdue')}
        {numberField('Fine grace period', 'fineGraceDays', 0, 365, 'Days after due date')}
        <label className="live-field">Fine per overdue day ({policy.currency})
          <input type="number" min="0" step="0.0001" value={policy.finePerDay}
            onChange={(event) => setPolicy((current) => current
              ? { ...current, finePerDay: Number(event.target.value) } : current)} required />
        </label>
        <label className="live-field">Maximum fine per loan ({policy.currency}; optional)
          <input type="number" min="0" step="0.0001" value={policy.fineCap ?? ''}
            onChange={(event) => setPolicy((current) => current
              ? { ...current, fineCap: event.target.value === '' ? null : Number(event.target.value) } : current)} />
        </label>
      </div>
      <p className="library-policy-note">A zero daily fine disables monetary charges. Active fines are posted as debits to the student finance ledger, using this policy’s currency. Saving the policy after an institution currency change applies the new currency to future charges.</p>
      <Button type="submit" loading={busy} disabled={busy}>Save policy</Button>
    </form>
  </Card>
}

function CataloguePage() {
  const [query, setQuery] = useState('')
  const [availabilityFilter, setAvailabilityFilter] = useState<'ALL' | 'AVAILABLE' | 'UNAVAILABLE'>('ALL')
  const [sortKey, setSortKey] = useState<'title' | 'isbn' | 'subject' | 'availableCopies'>('title')
  const [sortDir, setSortDir] = useState<TableSortDirection>('ascending')
  const [page, setPage] = useState(0)
  const [pageSize, setPageSize] = useState(defaultPageSize)
  const [result, setResult] = useState<ApiPage<ApiLibraryCatalogue> | null>(null)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const [showForm, setShowForm] = useState(false)
  const [importModalOpen, setImportModalOpen] = useState(false)
  const [importFile, setImportFile] = useState<File | null>(null)
  const [importProgress, setImportProgress] = useState<ImportProgress | null>(null)
  const [refreshKey, setRefreshKey] = useState(0)
  const [selectedId, setSelectedId] = useState('')
  const [selectedCatalogueIds, setSelectedCatalogueIds] = useState<string[]>([])
  const load = () => admissionsApi.libraryCatalogue(query, page, pageSize).then((data) => { setResult(data); setError('') }).catch((reason: unknown) => setError(messageOf(reason)))
  useEffect(() => { void load() }, [query, page, pageSize, refreshKey])
  useEffect(() => { setSelectedCatalogueIds([]) }, [page, pageSize, query, availabilityFilter, refreshKey])
  const toggleSort = (key: string) => {
    const next = key as typeof sortKey
    if (sortKey === next) setSortDir((current) => current === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(next); setSortDir('ascending') }
  }
  const filteredCatalogue = (result?.content ?? []).filter((item) =>
    availabilityFilter === 'ALL' || (availabilityFilter === 'AVAILABLE' ? item.availableCopies > 0 : item.availableCopies === 0))
  const sortedCatalogue = sortTableRows(filteredCatalogue, (item) => item[sortKey] ?? '', sortDir)

  const allPageSelected = Boolean(sortedCatalogue.length > 0
    && sortedCatalogue.every((item) => selectedCatalogueIds.includes(item.id)))
  const toggleCatalogueItem = (id: string) => setSelectedCatalogueIds((current) =>
    current.includes(id) ? current.filter((selectedId) => selectedId !== id) : [...current, id])
  const toggleAllCatalogueItems = () => setSelectedCatalogueIds(allPageSelected
    ? [] : sortedCatalogue.map((item) => item.id))
  const downloadImportTemplate = () => downloadCsv('library-catalogue-import-template.csv',
    ['title', 'author', 'isbn', 'publisher', 'subject', 'publicationYear', 'barcodes', 'location'], [])
  const downloadImportSample = () => downloadCsv('library-catalogue-import-sample.csv',
    ['title', 'author', 'isbn', 'publisher', 'subject', 'publicationYear', 'barcodes', 'location'], [[
      'Example Learning in Practice', 'Amina Example', '9780000000002', 'Example Academic Press',
      'Education', '2024', 'SAMPLE-COPY-001', 'Main Library',
    ]])
  const runImport = async () => {
    if (!importFile || busy) return
    setBusy(true)
    try {
      setImportProgress({ percentage: 0, label: 'Reading catalogue file' })
      const imported = await importCatalogue(importFile, () => setRefreshKey((value) => value + 1), setImportProgress)
      if (imported) {
        setImportModalOpen(false)
        setImportFile(null)
        setImportProgress(null)
      } else {
        setImportProgress(null)
      }
    } finally {
      setBusy(false)
    }
  }
  const exportRows = async (format: 'csv' | 'xlsx', selectedOnly = false) => {
    setBusy(true)
    try {
      const source = selectedOnly
        ? sortedCatalogue.filter((item) => selectedCatalogueIds.includes(item.id))
        : (await fetchAllPages((currentPage) => admissionsApi.libraryCatalogue(query, currentPage, 100)))
          .filter((item) => availabilityFilter === 'ALL' || (availabilityFilter === 'AVAILABLE' ? item.availableCopies > 0 : item.availableCopies === 0))
      const rows = source.map(({ title, author, isbn, publisher, subject, publicationYear, availableCopies }) => ({
        title, author, isbn: isbn ?? '', publisher: publisher ?? '', subject: subject ?? '',
        publicationYear: publicationYear ?? '', availableCopies,
      }))
      if (format === 'csv') downloadCsv('library-catalogue.csv', Object.keys(rows[0] ?? { title: '', author: '', isbn: '', publisher: '', subject: '', publicationYear: '', availableCopies: '' }), rows.map((row) => Object.values(row)))
      else {
        const normalizedRows = rows.map((row) => Object.fromEntries(
          Object.entries(row).map(([key, value]) => [key, normalizeExportCell(value)]),
        ))
        const sheet = XLSX.utils.json_to_sheet(normalizedRows)
        const workbook = XLSX.utils.book_new()
        XLSX.utils.book_append_sheet(workbook, sheet, 'Catalogue')
        XLSX.writeFile(workbook, 'library-catalogue.xlsx')
      }
    } catch (reason) { toast.error(messageOf(reason)) } finally { setBusy(false) }
  }

  return <div>
    <div className="staff-directory-controls">
      <ToolbarSearch value={query} onChange={(value) => { setQuery(value); setPage(0) }} placeholder="Search title, author, ISBN" ariaLabel="Search library catalogue" />
      <select className="live-field" value={availabilityFilter} onChange={(event) => setAvailabilityFilter(event.target.value as typeof availabilityFilter)} aria-label="Filter by availability"><option value="ALL">All availability</option><option value="AVAILABLE">Available copies</option><option value="UNAVAILABLE">No available copies</option></select>
      <div className="staff-directory-actions">
        <Button variant="outline" size="sm" exportFormat="csv" disabled={busy || !result?.totalElements} onClick={() => void exportRows('csv')}><ArrowDownToLine size={14} /> Matching CSV ({result?.totalElements ?? 0})</Button>
        <Button variant="outline" size="sm" exportFormat="excel" disabled={busy || !result?.totalElements} onClick={() => void exportRows('xlsx')}><ArrowDownToLine size={14} /> Matching Excel</Button>
        <Button type="button" variant="outline" size="sm" disabled={busy} onClick={() => setImportModalOpen(true)}><FilePlus2 size={14} /> Import CSV / Excel</Button>
        <Button size="sm" onClick={() => setShowForm((value) => !value)}><FilePlus2 size={14} /> Add title</Button>
        <Button variant="outline" size="sm" className="print-action" onClick={() => window.print()}><Printer size={14} /> Print</Button>
      </div>
    </div>
    {selectedCatalogueIds.length > 0 && <div className="bulk-selection-toolbar" aria-live="polite">
      <span>{selectedCatalogueIds.length} selected on this page</span>
      <Button type="button" variant="outline" size="sm" exportFormat="csv" disabled={busy} onClick={() => void exportRows('csv', true)}><ArrowDownToLine size={14} />Export selected ({selectedCatalogueIds.length})</Button>
      <Button type="button" variant="ghost" size="sm" onClick={() => setSelectedCatalogueIds([])}>Clear</Button>
    </div>}
    {importModalOpen && <ModalShell title="Import library catalogue" description="Upload a CSV or Excel file with catalogue details and optional copy barcodes." onClose={() => { if (!busy) { setImportModalOpen(false); setImportFile(null); setImportProgress(null) } }} footer={<>
      <Button type="button" variant="ghost" disabled={busy} onClick={() => { setImportModalOpen(false); setImportFile(null); setImportProgress(null) }}>Cancel</Button>
      <Button type="button" disabled={!importFile || busy} loading={busy} onClick={() => void runImport()}>Import catalogue</Button>
    </>}>
      <ImportFilePicker accept=".csv,.xlsx" file={importFile} onFileChange={file=>{setImportFile(file);setImportProgress(null)}}
        templateFileName="library-catalogue-import-template.csv" onDownloadTemplate={downloadImportTemplate}
        sampleFileName="library-catalogue-import-sample.csv" onDownloadSample={downloadImportSample}
        progress={importProgress} disabled={busy}/>
    </ModalShell>}
    {showForm && <CatalogueCreateForm onCancel={() => setShowForm(false)} onCreated={() => { setShowForm(false); setRefreshKey((value) => value + 1) }} />}
    {error ? <ErrorState title="Could not load catalogue" description={error} onRetry={() => setRefreshKey((value) => value + 1)} /> :
      !result ? <TableSkeleton rows={5} columns={6} label="Loading catalogue" /> :
        <Card className="live-table-card"><div className="live-table-heading"><div><h2>Catalogue titles</h2><p>{sortedCatalogue.length} matching on page · {result.totalElements} total server titles</p></div></div><div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th className="bulk-select-cell"><input type="checkbox" checked={allPageSelected} onChange={toggleAllCatalogueItems} aria-label="Select all catalogue titles on this page" /></th><SortableTableHeader label="Title / author" sortKey="title" activeSortKey={sortKey} direction={sortDir} onSort={toggleSort} /><SortableTableHeader label="ISBN" sortKey="isbn" activeSortKey={sortKey} direction={sortDir} onSort={toggleSort} /><SortableTableHeader label="Subject" sortKey="subject" activeSortKey={sortKey} direction={sortDir} onSort={toggleSort} /><SortableTableHeader label="Available" sortKey="availableCopies" activeSortKey={sortKey} direction={sortDir} onSort={toggleSort} /><th>Copies</th></tr></thead><tbody>
          {sortedCatalogue.length === 0 ? <TableEmptyRow colSpan={6} message="No catalogue titles match this search." actionLabel={(query || availabilityFilter !== 'ALL') ? 'Clear filters' : undefined} onAction={(query || availabilityFilter !== 'ALL') ? () => { setQuery(''); setAvailabilityFilter('ALL'); setPage(0) } : undefined} /> : sortedCatalogue.map((item) => <CatalogueRow key={item.id} item={item} selected={selectedId === item.id} selectedForExport={selectedCatalogueIds.includes(item.id)} onSelectForExport={() => toggleCatalogueItem(item.id)} onSelect={() => setSelectedId(selectedId === item.id ? '' : item.id)} onChanged={() => setRefreshKey((value) => value + 1)} />)}
        </tbody></table></div><TablePagination page={page} pageSize={pageSize} total={result.totalElements} pageCountOverride={result.totalPages} onPageChange={setPage} onPageSizeChange={(size) => { setPageSize(size); setPage(0) }} label="Catalogue pages" /></Card>}
  </div>
}

function CatalogueCreateForm({ onCancel, onCreated }: { onCancel: () => void; onCreated: () => void }) {
  const [busy, setBusy] = useState(false)
  const [lookingUp, setLookingUp] = useState(false)
  const [error, setError] = useState('')
  const [title, setTitle] = useState('')
  const [author, setAuthor] = useState('')
  const [isbn, setIsbn] = useState('')
  const [subject, setSubject] = useState('')
  const [publicationYear, setPublicationYear] = useState('')

  const lookupIsbn = async () => {
    const clean = isbn.trim()
    if (!clean) { toast.error('Enter an ISBN first.'); return }
    setLookingUp(true); setError('')
    try {
      const meta = await admissionsApi.lookupIsbnMetadata(clean)
      if (meta.title) setTitle(meta.title)
      if (meta.author) setAuthor(meta.author)
      if (meta.publisher && !subject) setSubject(meta.publisher)
      if (meta.publicationYear) setPublicationYear(String(meta.publicationYear))
      toast.success(`Metadata loaded from ${meta.source}.`)
    } catch (reason) {
      toast.error(messageOf(reason))
    } finally { setLookingUp(false) }
  }

  const submit = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setBusy(true)
    try {
      await admissionsApi.createLibraryTitle({
        title: title.trim(), author: author.trim(),
        isbn: isbn.trim(), subject: subject.trim(),
        publicationYear: publicationYear ? Number(publicationYear) : undefined,
      })
      toast.success('Catalogue title created.')
      onCreated()
    } catch (reason) { setError(messageOf(reason)) } finally { setBusy(false) }
  }
  return <Card className="live-form-card"><form onSubmit={submit}><div className="live-form-heading"><strong>Add catalogue title</strong><Button type="button" variant="ghost" size="sm" onClick={onCancel}>Cancel</Button></div>
    <div className="live-form-grid">
      <label className="live-field"><span>ISBN</span><div style={{ display: 'flex', gap: 6 }}><input name="isbn" value={isbn} onChange={(e) => setIsbn(e.target.value)} placeholder="e.g. 9780134685991" /><Button type="button" size="sm" variant="outline" loading={lookingUp} onClick={() => void lookupIsbn()}>Lookup</Button></div></label>
      <label className="live-field"><span>Title</span><input name="title" required value={title} onChange={(e) => setTitle(e.target.value)} /></label>
      <label className="live-field"><span>Author</span><input name="author" required value={author} onChange={(e) => setAuthor(e.target.value)} /></label>
      <label className="live-field"><span>Subject</span><input name="subject" value={subject} onChange={(e) => setSubject(e.target.value)} /></label>
      <label className="live-field"><span>Publication year</span><input name="publicationYear" type="number" value={publicationYear} onChange={(e) => setPublicationYear(e.target.value)} /></label>
    </div>
    {error && <p className="live-form-error">{error}</p>}<Button type="submit" loading={busy}>Save title</Button>
  </form></Card>
}

function CatalogueRow({ item, selected, selectedForExport, onSelectForExport, onSelect, onChanged }: {
  item: ApiLibraryCatalogue
  selected: boolean
  selectedForExport: boolean
  onSelectForExport: () => void
  onSelect: () => void
  onChanged: () => void
}) {
  return <>
    <tr><td className="bulk-select-cell"><input type="checkbox" checked={selectedForExport} onChange={onSelectForExport} aria-label={`Select ${item.title}`} /></td><td><strong>{item.title}</strong><small>{item.author}{item.publisher ? ` · ${item.publisher}` : ''}</small></td><td>{item.isbn || '—'}</td><td>{item.subject || '—'}</td><td><Badge tone={item.availableCopies ? 'success' : 'warning'}>{item.availableCopies} available</Badge></td><td><Button variant="outline" size="sm" onClick={onSelect}>{selected ? 'Hide' : 'Manage copies'}</Button></td></tr>
    {selected && <tr><td colSpan={6}><CopiesPanel item={item} onChanged={onChanged} /></td></tr>}
  </>
}

function CopiesPanel({ item, onChanged }: { item: ApiLibraryCatalogue; onChanged: () => void }) {
  const [copies, setCopies] = useState<ApiLibraryCopy[]>([])
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  useEffect(() => { void admissionsApi.libraryCopies(item.id, 0, 100).then((data) => setCopies(data.content)).catch((reason: unknown) => setError(messageOf(reason))) }, [item.id])
  const add = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    setBusy(true)
    try {
      const copy = await admissionsApi.addLibraryCopy(item.id, { barcode: String(form.get('barcode')), location: String(form.get('location')) })
      setCopies((current) => [...current, copy])
      formElement.reset()
      onChanged()
      toast.success('Copy added.')
    } catch (reason) { setError(messageOf(reason)) } finally { setBusy(false) }
  }
  return <div className="library-copies-panel"><strong>Physical copies · {item.title}</strong>
    {error && <p className="live-form-error">{error}</p>}
    {copies.map((copy) => <span className="library-copy-chip" key={copy.id}>{copy.barcode} · {copy.location}
      <select aria-label={`Status for copy ${copy.barcode}`} value={copy.status} disabled={copy.status === 'ON_LOAN'} onChange={async (event) => {
        const status = event.target.value as ApiLibraryCopy['status']
        try {
          const updated = await admissionsApi.changeLibraryCopyStatus(copy.id, status)
          setCopies((current) => current.map((row) => row.id === updated.id ? updated : row))
          onChanged()
        } catch (reason) { setError(messageOf(reason)) }
      }}>{(copy.status === 'ON_LOAN' ? ['ON_LOAN'] : ['AVAILABLE', 'LOST', 'REPAIR']).map((status) => <option value={status} key={status}>{status.replace('_', ' ')}</option>)}</select></span>)}
    {copies.length === 0 && !error && <EmptyNotice>No physical copies have been registered.</EmptyNotice>}
    <form className="library-inline-form" onSubmit={add}><input name="barcode" placeholder="Barcode" required maxLength={50} /><input name="location" placeholder="Shelf / location" required maxLength={100} /><Button size="sm" type="submit" loading={busy}>Add copy</Button></form>
  </div>
}

function CirculationPage({ overdueOnly }: { overdueOnly: boolean }) {
  const [result, setResult] = useState<ApiPage<ApiLibraryLoan> | null>(null)
  const [policy, setPolicy] = useState<ApiLibraryPolicy | null>(null)
  const [reservations, setReservations] = useState<ApiPage<ApiLibraryReservation> | null>(null)
  const [reservationStudent, setReservationStudent] = useState('')
  const [reservationQuery, setReservationQuery] = useState('')
  const [reservationTitle, setReservationTitle] = useState<ApiLibraryCatalogue | null>(null)
  const [catalogueOptions, setCatalogueOptions] = useState<ApiLibraryCatalogue[]>([])
  const [catalogueSearchLoading, setCatalogueSearchLoading] = useState(false)
  const [catalogueSearchError, setCatalogueSearchError] = useState('')
  const [page, setPage] = useState(0)
  const [loanPageSize, setLoanPageSize] = useState(defaultPageSize)
  const [loanQuery, setLoanQuery] = useState('')
  const [loanFilter, setLoanFilter] = useState<'ALL' | 'OVERDUE' | 'ON_TIME' | 'WITH_FINES'>('ALL')
  const [loanSortKey, setLoanSortKey] = useState<'title' | 'studentName' | 'issuedAt' | 'dueOn' | 'overdueDays'>('dueOn')
  const [loanSortDir, setLoanSortDir] = useState<TableSortDirection>('ascending')
  const [reservationPage, setReservationPage] = useState(0)
  const [reservationPageSize, setReservationPageSize] = useState(defaultPageSize)
  const [reservationSearch, setReservationSearch] = useState('')
  const [reservationStatusFilter, setReservationStatusFilter] = useState<'ALL' | ApiLibraryReservation['status']>('ALL')
  const [reservationSortKey, setReservationSortKey] = useState<'title' | 'studentName' | 'status' | 'requestedAt'>('requestedAt')
  const [reservationSortDir, setReservationSortDir] = useState<TableSortDirection>('descending')
  const [studentNumber, setStudentNumber] = useState('')
  const [barcode, setBarcode] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [refreshKey, setRefreshKey] = useState(0)
  useEffect(() => {
    void admissionsApi.libraryPolicy().then(setPolicy).catch((reason: unknown) => setError(messageOf(reason)))
  }, [refreshKey])
  useEffect(() => { void admissionsApi.libraryLoans(page, loanPageSize, overdueOnly).then((data) => { setResult(data); setError('') }).catch((reason: unknown) => setError(messageOf(reason))) }, [refreshKey, page, loanPageSize, overdueOnly])
  useEffect(() => {
    if (overdueOnly) return
    void admissionsApi.libraryReservations(reservationPage, reservationPageSize, reservationStatusFilter === 'ALL' ? undefined : reservationStatusFilter)
      .then(setReservations)
      .catch((reason: unknown) => setError(messageOf(reason)))
  }, [refreshKey, overdueOnly, reservationPage, reservationPageSize, reservationStatusFilter])
  useEffect(() => {
    let active = true
    const query = reservationQuery.trim()
    setCatalogueSearchError('')
    if (reservationTitle || query.length < 2) {
      setCatalogueOptions([])
      setCatalogueSearchLoading(false)
      return () => { active = false }
    }
    setCatalogueSearchLoading(true)
    const timer = window.setTimeout(() => {
      void admissionsApi.libraryCatalogue(query, 0, 8)
        .then((pageResult) => { if (active) setCatalogueOptions(pageResult.content) })
        .catch((reason: unknown) => { if (active) setCatalogueSearchError(messageOf(reason)) })
        .finally(() => { if (active) setCatalogueSearchLoading(false) })
    }, 220)
    return () => { active = false; window.clearTimeout(timer) }
  }, [reservationQuery, reservationTitle])
  const visibleLoans = useMemo(() => {
    const q = loanQuery.trim().toLowerCase()
    const filtered = (result?.content ?? []).filter((loan) => {
      if (q && !`${loan.title} ${loan.barcode} ${loan.studentName} ${loan.studentNumber}`.toLowerCase().includes(q)) return false
      if (loanFilter === 'OVERDUE' && loan.overdueDays <= 0) return false
      if (loanFilter === 'ON_TIME' && loan.overdueDays > 0) return false
      if (loanFilter === 'WITH_FINES' && loan.fines.length === 0) return false
      return true
    })
    return sortTableRows(filtered, (loan) => loan[loanSortKey], loanSortDir)
  }, [result, loanQuery, loanFilter, loanSortKey, loanSortDir])
  const toggleLoanSort = (key: string) => {
    const next = key as typeof loanSortKey
    if (loanSortKey === next) setLoanSortDir((current) => current === 'ascending' ? 'descending' : 'ascending')
    else { setLoanSortKey(next); setLoanSortDir('ascending') }
  }
  const visibleReservations = useMemo(() => {
    const q = reservationSearch.trim().toLowerCase()
    const filtered = (reservations?.content ?? []).filter((reservation) =>
      !q || `${reservation.title} ${reservation.studentName} ${reservation.studentNumber} ${reservation.copyBarcode ?? ''} ${reservation.status}`.toLowerCase().includes(q))
    return sortTableRows(filtered, (reservation) => reservation[reservationSortKey], reservationSortDir)
  }, [reservations, reservationSearch, reservationSortKey, reservationSortDir])
  const toggleReservationSort = (key: string) => {
    const next = key as typeof reservationSortKey
    if (reservationSortKey === next) setReservationSortDir((current) => current === 'ascending' ? 'descending' : 'ascending')
    else { setReservationSortKey(next); setReservationSortDir('ascending') }
  }
  const checkout = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setBusy(true)
    try {
      await admissionsApi.checkoutLibraryCopy({ barcode, studentNumber })
      setStudentNumber(''); setBarcode('')
      setRefreshKey((value) => value + 1)
      toast.success(`Book checked out for ${policy?.loanDays ?? 14} days.`)
    } catch (reason) { setError(messageOf(reason)) } finally { setBusy(false) }
  }
  const mutateLoan = async (loan: ApiLibraryLoan, action: 'return' | 'renew') => {
    setBusy(true)
    try {
      if (action === 'return') await admissionsApi.returnLibraryLoan(loan.id)
      else await admissionsApi.renewLibraryLoan(loan.id)
      setRefreshKey((value) => value + 1)
      toast.success(action === 'return' ? 'Book returned.' : 'Loan renewed.')
    } catch (reason) { setError(messageOf(reason)) } finally { setBusy(false) }
  }
  const reserve = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!reservationTitle) {
      setCatalogueSearchError('Select a catalogue title before placing the reservation.')
      return
    }
    setBusy(true)
    try {
      const reservation = await admissionsApi.reserveLibraryCopy(reservationTitle.id, reservationStudent)
      setReservationStudent('')
      setReservationTitle(null)
      setReservationQuery('')
      setRefreshKey((value) => value + 1)
      toast.success(reservation.status === 'READY' ? 'Copy is ready for pickup.' : 'Library reservation queued.')
    } catch (reason) { setError(messageOf(reason)) } finally { setBusy(false) }
  }
  const cancelReservation = async (reservation: ApiLibraryReservation) => {
    setBusy(true)
    try {
      await admissionsApi.cancelLibraryReservation(reservation.id)
      setRefreshKey((value) => value + 1)
      toast.success('Library reservation cancelled.')
    } catch (reason) { setError(messageOf(reason)) } finally { setBusy(false) }
  }
  return <div>
    {!overdueOnly && <Card className="live-form-card"><form className="library-checkout-form" onSubmit={checkout}><div><strong>Check out a copy</strong><small>Student number and physical copy barcode are required. Default loan period: {policy?.loanDays ?? 14} days.</small></div><input value={studentNumber} onChange={(event) => setStudentNumber(event.target.value)} placeholder="Student number" required /><input value={barcode} onChange={(event) => setBarcode(event.target.value)} placeholder="Copy barcode" required /><Button type="submit" loading={busy}>Check out</Button></form></Card>}
    {!overdueOnly && <Card className="live-form-card"><form className="library-checkout-form library-reservation-form" onSubmit={reserve}>
      <div><strong>Reserve a title</strong><small>Search for the book by title, author, or ISBN, then select the student.</small></div>
      <div className="library-title-search">
        <input aria-label="Search catalogue titles" aria-autocomplete="list" aria-expanded={!reservationTitle && reservationQuery.trim().length >= 2}
          aria-controls="library-reservation-title-options" value={reservationTitle ? `${reservationTitle.title} · ${reservationTitle.author}` : reservationQuery}
          onChange={(event) => { setReservationTitle(null); setReservationQuery(event.target.value) }}
          placeholder="Search catalogue" required />
        {!reservationTitle && reservationQuery.trim().length >= 2 && <div className="library-title-suggestions" id="library-reservation-title-options" role="listbox" aria-label="Catalogue title suggestions">
          {catalogueSearchLoading ? <span role="status">Searching catalogue…</span> : catalogueSearchError ? <span role="alert">{catalogueSearchError}</span> : catalogueOptions.length ? catalogueOptions.map((item) =>
            <button type="button" role="option" aria-selected="false" key={item.id} onClick={() => setReservationTitle(item)}>
              <strong>{item.title}</strong><small>{item.author}{item.isbn ? ` · ${item.isbn}` : ''}</small>
            </button>) : <span>No catalogue titles match this search.</span>}
        </div>}
      </div>
      <input value={reservationStudent} onChange={(event) => setReservationStudent(event.target.value)} placeholder="Student number" aria-label="Student number for reservation" required />
      <Button type="submit" loading={busy} disabled={!reservationTitle}>Reserve</Button>
    </form></Card>}
    {error && <ErrorState title="Library action failed" description={error} onRetry={() => setRefreshKey((value) => value + 1)} />}
    {!result ? <TableSkeleton rows={5} columns={6} label="Loading circulation records" /> :
      <><div className="table-filter-row">
<div className="live-form-grid academic-list-filters">
<label className="live-field"><span>Search loans</span><input type="search" value={loanQuery} onChange={(event) => setLoanQuery(event.target.value)} placeholder="Title, barcode, or student" /></label>
{!overdueOnly && <label className="live-field"><span>Loan filter</span><select value={loanFilter} onChange={(event) => setLoanFilter(event.target.value as typeof loanFilter)}><option value="ALL">All active loans</option><option value="OVERDUE">Overdue only</option><option value="ON_TIME">On time</option><option value="WITH_FINES">With fines</option></select></label>}
</div>
<Button variant="outline" size="sm" className="print-action" onClick={() => window.print()}><Printer size={14} /> Print</Button>
</div><Card className="live-table-card"><div className="live-table-heading"><div><h2>{overdueOnly ? 'Overdue loans' : 'Active circulation'}</h2><p>{visibleLoans.length} matching on page · {result.totalElements} total server loans · {overdueOnly
        ? policy?.finePerDay ? `Fines accrue at ${formatMoney(policy.finePerDay, policy.currency)} per day after ${policy.fineGraceDays} grace day(s).` : 'Overdue notices are sent automatically; monetary fines are currently disabled.'
        : 'Open loans, due dates, accrued fines, and borrower actions.'}</p></div></div>
        <div className="table-responsive"><table className="data-table live-data-table"><thead><tr><SortableTableHeader label="Book / copy" sortKey="title" activeSortKey={loanSortKey} direction={loanSortDir} onSort={toggleLoanSort} /><SortableTableHeader label="Borrower" sortKey="studentName" activeSortKey={loanSortKey} direction={loanSortDir} onSort={toggleLoanSort} /><SortableTableHeader label="Issued" sortKey="issuedAt" activeSortKey={loanSortKey} direction={loanSortDir} onSort={toggleLoanSort} /><SortableTableHeader label="Due" sortKey="dueOn" activeSortKey={loanSortKey} direction={loanSortDir} onSort={toggleLoanSort} /><SortableTableHeader label="Overdue days" sortKey="overdueDays" activeSortKey={loanSortKey} direction={loanSortDir} onSort={toggleLoanSort} /><th>Fine total</th>{!overdueOnly && <th>Actions</th>}</tr></thead><tbody>
          {visibleLoans.length === 0 ? <TableEmptyRow colSpan={overdueOnly ? 6 : 7} message={overdueOnly ? 'No overdue loans.' : 'No active loans match these filters.'} actionLabel={(loanQuery || loanFilter !== 'ALL') ? 'Clear filters' : undefined} onAction={(loanQuery || loanFilter !== 'ALL') ? () => { setLoanQuery(''); setLoanFilter('ALL') } : undefined} /> : visibleLoans.map((loan) => <tr key={loan.id}><td><strong>{loan.title}</strong><small>{loan.barcode}</small></td><td>{loan.studentName}<small>{loan.studentNumber}</small></td><td>{new Date(loan.issuedAt).toLocaleDateString()}</td><td><Badge tone={loan.overdueDays ? 'danger' : 'neutral'}>{loan.dueOn}{loan.overdueDays ? ` · ${loan.overdueDays} days overdue` : ''}</Badge></td><td>{loan.overdueDays}</td><td>{loan.fines.length ? loan.fines.map((fine) => formatMoney(fine.amount, fine.currency)).join(' + ') : formatMoney(0, loan.currency)}</td>{!overdueOnly && <td><TableRowActions actions={[
  { label: 'Renew loan', icon: RefreshCw, tone: 'info', disabled: busy || loan.overdueDays > 0 || loan.renewalCount >= (policy?.maxRenewals ?? 1), onClick: () => void mutateLoan(loan, 'renew') },
  { label: 'Return book', icon: CheckCircle2, tone: 'success', disabled: busy, onClick: () => void mutateLoan(loan, 'return') },
]} /></td>}</tr>)}
        </tbody></table></div><TablePagination page={page} pageSize={loanPageSize} total={result.totalElements} pageCountOverride={result.totalPages} onPageChange={setPage} onPageSizeChange={(size) => { setLoanPageSize(size); setPage(0) }} label="Circulation loan pages" />
      </Card></>}
    {!overdueOnly && reservations && <><div className="table-filter-row">
<div className="live-form-grid academic-list-filters">
<label className="live-field"><span>Search reservations</span><input type="search" value={reservationSearch} onChange={(event) => setReservationSearch(event.target.value)} placeholder="Title, student, or copy barcode" /></label>
<label className="live-field"><span>Status</span><select value={reservationStatusFilter} onChange={(event) => { setReservationStatusFilter(event.target.value as typeof reservationStatusFilter); setReservationPage(0) }}><option value="ALL">All statuses</option><option value="PENDING">Pending</option><option value="READY">Ready for pickup</option><option value="FULFILLED">Fulfilled</option><option value="CANCELLED">Cancelled</option><option value="EXPIRED">Expired</option></select></label>
</div>
</div><Card className="live-table-card"><div className="live-table-heading"><div><h2>Reservation queue</h2><p>{visibleReservations.length} matching on page · {reservations.totalElements} total server reservations · Available copies are offered in request order.</p></div></div>
      <div className="table-responsive"><table className="data-table live-data-table"><thead><tr><SortableTableHeader label="Title" sortKey="title" activeSortKey={reservationSortKey} direction={reservationSortDir} onSort={toggleReservationSort} /><SortableTableHeader label="Student" sortKey="studentName" activeSortKey={reservationSortKey} direction={reservationSortDir} onSort={toggleReservationSort} /><SortableTableHeader label="Status" sortKey="status" activeSortKey={reservationSortKey} direction={reservationSortDir} onSort={toggleReservationSort} /><th>Assigned copy</th><SortableTableHeader label="Requested" sortKey="requestedAt" activeSortKey={reservationSortKey} direction={reservationSortDir} onSort={toggleReservationSort} /><th>Expires</th><th>Actions</th></tr></thead><tbody>{visibleReservations.length ? visibleReservations.map((reservation) => <tr key={reservation.id}><td>{reservation.title}</td><td>{reservation.studentName}<small>{reservation.studentNumber}</small></td><td><Badge tone={reservation.status === 'READY' ? 'success' : reservation.status === 'CANCELLED' || reservation.status === 'EXPIRED' ? 'danger' : 'neutral'}>{reservation.status}</Badge></td><td>{reservation.copyBarcode ?? '—'}</td><td>{new Date(reservation.requestedAt).toLocaleString()}</td><td>{reservation.status === 'PENDING' || reservation.status === 'READY' ? new Date(reservation.expiresAt).toLocaleString() : '—'}</td><td>{reservation.status === 'PENDING' || reservation.status === 'READY' ? <Button size="sm" variant="outline" disabled={busy} onClick={() => void cancelReservation(reservation)}>Cancel</Button> : '—'}</td></tr>) : <TableEmptyRow colSpan={7} message="No library reservations match these filters." actionLabel={(reservationSearch || reservationStatusFilter !== 'ALL') ? 'Clear filters' : undefined} onAction={(reservationSearch || reservationStatusFilter !== 'ALL') ? () => { setReservationSearch(''); setReservationStatusFilter('ALL'); setReservationPage(0) } : undefined} />}</tbody></table></div>
      <TablePagination page={reservationPage} pageSize={reservationPageSize} total={reservations.totalElements} pageCountOverride={reservations.totalPages} onPageChange={setReservationPage} onPageSizeChange={(size) => { setReservationPageSize(size); setReservationPage(0) }} label="Reservation queue pages" />
    </Card></>}
    {!overdueOnly && <DigitalLoansPanel />}
  </div>
}

function DigitalLoansPanel() {
  const [items, setItems] = useState<ApiRepositoryItem[]>([])
  const [loans, setLoans] = useState<ApiDigitalLoan[]>([])
  const [error, setError] = useState('')
  const [busyId, setBusyId] = useState('')
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    let active = true
    void Promise.all([
      admissionsApi.libraryRepositoryItems().catch(() => [] as ApiRepositoryItem[]),
      admissionsApi.digitalLoans().catch(() => [] as ApiDigitalLoan[]),
    ]).then(([repositoryItems, digitalLoans]) => {
      if (!active) return
      setItems(repositoryItems)
      setLoans(digitalLoans)
      setError('')
    }).catch((reason: unknown) => { if (active) setError(messageOf(reason)) })
    return () => { active = false }
  }, [reloadKey])

  const refresh = () => setReloadKey((key) => key + 1)

  const borrow = async (item: ApiRepositoryItem) => {
    const input = await promptInput({
      title: `Borrow "${item.title}"`,
      label: 'Borrower label (optional — defaults to your account)',
      placeholder: 'Leave blank to use your account name',
      confirmText: 'Create 14-day loan',
      tone: 'primary',
    })
    if (input === null) return
    const borrowerLabel = input.trim() || undefined
    setBusyId(item.id)
    void admissionsApi.checkoutDigitalLoan(item.id, borrowerLabel)
      .then(() => { toast.success('Digital loan created — 14-day term.'); refresh() })
      .catch((reason: unknown) => toast.error(messageOf(reason)))
      .finally(() => setBusyId(''))
  }

  const returnLoan = (loan: ApiDigitalLoan) => {
    setBusyId(loan.id)
    void admissionsApi.returnDigitalLoan(loan.id)
      .then(() => { toast.success('Digital loan returned.'); refresh() })
      .catch((reason: unknown) => toast.error(messageOf(reason)))
      .finally(() => setBusyId(''))
  }

  const activeLoans = loans.filter((loan) => loan.status === 'ACTIVE')
  const returnedLoans = loans.filter((loan) => loan.status !== 'ACTIVE')

  return <Card className="live-table-card">
    <div className="live-table-heading"><div><h2>Digital repository loans</h2>
      <p>Published, non-embargoed repository items can be borrowed digitally for 14 days; one active loan per borrower and item.</p></div>
      <Button variant="outline" size="sm" onClick={refresh}><RefreshCw size={14} /> Refresh</Button></div>
    {error && <p role="alert">{error}</p>}
    <h3>Available digital items</h3>
    {items.length ? <div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Title</th><th>Author</th><th>Access</th><th>Action</th></tr></thead>
      <tbody>{items.map((item) => <tr key={item.id}>
        <td><strong>{item.title}</strong></td><td>{item.author}</td>
        <td>{item.published ? (item.accessible ? <Badge tone="success">Accessible</Badge> : <Badge tone="warning">Embargoed / restricted</Badge>) : <Badge tone="neutral">Unpublished</Badge>}
          {item.embargoUntil && <small>Embargo until {item.embargoUntil}</small>}</td>
        <td>{item.published && item.accessible
          ? <Button size="sm" disabled={busyId === item.id} onClick={() => borrow(item)}>Borrow digitally</Button>
          : '—'}</td>
      </tr>)}</tbody></table></div>
      : <p>No digital repository items are recorded yet.</p>}
    <h3>Active loans ({activeLoans.length})</h3>
    {activeLoans.length ? <div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Title</th><th>Borrower</th><th>Borrowed</th><th>Due</th><th>Action</th></tr></thead>
      <tbody>{activeLoans.map((loan) => <tr key={loan.id}>
        <td><strong>{loan.title}</strong></td><td>{loan.borrowerLabel ?? maskDatabaseId(loan.borrowerAccountId)}</td>
        <td>{loan.borrowedAt ? new Date(loan.borrowedAt).toLocaleDateString() : '—'}</td>
        <td>{loan.dueAt ? new Date(loan.dueAt).toLocaleDateString() : '—'}</td>
        <td><Button size="sm" variant="outline" disabled={busyId === loan.id} onClick={() => returnLoan(loan)}>Record return</Button></td>
      </tr>)}</tbody></table></div>
      : <p>No active digital loans.</p>}
    {returnedLoans.length > 0 && <>
      <h3>Returned loans ({returnedLoans.length})</h3>
      <div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Title</th><th>Borrower</th><th>Returned</th><th>Status</th></tr></thead>
        <tbody>{returnedLoans.map((loan) => <tr key={loan.id}>
          <td><strong>{loan.title}</strong></td><td>{loan.borrowerLabel ?? maskDatabaseId(loan.borrowerAccountId)}</td>
          <td>{loan.returnedAt ? new Date(loan.returnedAt).toLocaleDateString() : '—'}</td>
          <td><Badge tone="neutral">{loan.status}</Badge></td>
        </tr>)}</tbody></table></div>
    </>}
  </Card>
}

function ClearancesPage() {
  const [studentNumber, setStudentNumber] = useState('')
  const [clearanceQuery, setClearanceQuery] = useState('')
  const [clearanceStatus, setClearanceStatus] = useState<'ALL' | 'CLEARED' | 'BLOCKED'>('ALL')
  const [sortKey, setSortKey] = useState<'studentName' | 'status' | 'checkedAt'>('checkedAt')
  const [sortDir, setSortDir] = useState<TableSortDirection>('descending')
  const [rows, setRows] = useState<ApiLibraryClearance[] | null>(null)
  const [total, setTotal] = useState(0)
  const [page, setPage] = useState(0)
  const [pageSize, setPageSize] = useState(defaultPageSize)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const [refreshKey, setRefreshKey] = useState(0)
  useEffect(() => { void admissionsApi.libraryClearances(page, pageSize).then((data) => { setRows(data.content); setTotal(data.totalElements); setError('') }).catch((reason: unknown) => setError(messageOf(reason))) }, [refreshKey, page, pageSize])
  const toggleSort = (key: string) => {
    const next = key as typeof sortKey
    if (sortKey === next) setSortDir((current) => current === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(next); setSortDir('ascending') }
  }
  const visibleClearances = useMemo(() => {
    const q = clearanceQuery.trim().toLowerCase()
    const filtered = (rows ?? []).filter((row) =>
      (!q || `${row.studentName} ${row.studentNumber} ${row.reason}`.toLowerCase().includes(q)) &&
      (clearanceStatus === 'ALL' || row.status === clearanceStatus))
    return sortTableRows(filtered, (row) => row[sortKey], sortDir)
  }, [rows, clearanceQuery, clearanceStatus, sortKey, sortDir])
  const submit = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setBusy(true)
    try {
      const result = await admissionsApi.checkLibraryClearance(studentNumber)
      setStudentNumber('')
      toast.success(`Library clearance: ${result.status.toLowerCase()}`)
      setRefreshKey((value) => value + 1)
    } catch (reason) { setError(messageOf(reason)) } finally { setBusy(false) }
  }
  return <div>
    <Card className="live-form-card"><form className="library-checkout-form" onSubmit={submit}><div><strong>Check student clearance</strong><small>Checks for currently unreturned library items and records the result.</small></div><input value={studentNumber} onChange={(event) => setStudentNumber(event.target.value)} placeholder="Student number" required /><Button type="submit" loading={busy}><ShieldCheck size={14} /> Check clearance</Button></form></Card>
    {error && <ErrorState title="Could not process clearance" description={error} onRetry={() => setRefreshKey((value) => value + 1)} />}
    {!rows ? <TableSkeleton rows={5} columns={4} label="Loading clearance history" /> :
      <><div className="table-filter-row">
<div className="live-form-grid academic-list-filters">
<label className="live-field"><span>Search clearances</span><input type="search" value={clearanceQuery} onChange={(event) => setClearanceQuery(event.target.value)} placeholder="Student name, number, or reason" /></label>
<label className="live-field"><span>Status</span><select value={clearanceStatus} onChange={(event) => setClearanceStatus(event.target.value as typeof clearanceStatus)}><option value="ALL">All statuses</option><option value="CLEARED">Cleared</option><option value="BLOCKED">Blocked</option></select></label>
</div>
<Button variant="outline" size="sm" className="print-action" onClick={() => window.print()}><Printer size={14} /> Print</Button>
</div><Card className="live-table-card"><div className="live-table-heading"><div><h2>Clearance history</h2><p>{visibleClearances.length} matching on page · {total} total server checks</p></div></div>
        <div className="table-responsive"><table className="data-table live-data-table"><thead><tr><SortableTableHeader label="Student" sortKey="studentName" activeSortKey={sortKey} direction={sortDir} onSort={toggleSort} /><SortableTableHeader label="Result" sortKey="status" activeSortKey={sortKey} direction={sortDir} onSort={toggleSort} /><th>Reason</th><SortableTableHeader label="Checked" sortKey="checkedAt" activeSortKey={sortKey} direction={sortDir} onSort={toggleSort} /></tr></thead><tbody>{visibleClearances.length === 0 ? <TableEmptyRow colSpan={4} message="No clearance checks match these filters." actionLabel={(clearanceQuery || clearanceStatus !== 'ALL') ? 'Clear filters' : undefined} onAction={(clearanceQuery || clearanceStatus !== 'ALL') ? () => { setClearanceQuery(''); setClearanceStatus('ALL') } : undefined} /> : visibleClearances.map((row) => <tr key={row.id}><td><strong>{row.studentName}</strong><small>{row.studentNumber}</small></td><td><Badge tone={row.status === 'CLEARED' ? 'success' : 'warning'}>{row.status}</Badge></td><td>{row.reason}</td><td>{new Date(row.checkedAt).toLocaleString()}</td></tr>)}</tbody></table></div>
        <TablePagination page={page} pageSize={pageSize} total={total} onPageChange={setPage} onPageSizeChange={(size) => { setPageSize(size); setPage(0) }} label="Library clearance pages" />
      </Card></>}
  </div>
}

const templateDefaults = {
  templateKey: 'STUDENT-STATUS',
  name: 'Student status letter',
  documentTitle: 'OFFICIAL STUDENT STATUS LETTER',
  institutionName: 'Institution name',
  institutionAddress: '',
  logoUrl: null,
  logoAssetId: null,
  headerText: 'Registrar’s Office',
  bodyText: 'To whom it may concern,\n\nThis letter confirms that {{studentName}} (student number {{studentNumber}}) is registered with our institution.\n\nIssued on {{issuedDate}}. Reference: {{documentReference}}.',
  signatureLabel: 'Registrar',
  footerText: 'This document was issued electronically by the institution.',
}

export function OfficialDocumentTemplates() {
  const { can } = useAppContext()
  const canWrite = can('documents:write')
  const canApprove = can('documents:approve')
  const [templates, setTemplates] = useState<ApiDocumentTemplate[] | null>(null)
  const [issued, setIssued] = useState<ApiIssuedDocument[] | null>(null)
  const [editing, setEditing] = useState<Partial<ApiDocumentTemplate>>(templateDefaults)
  const [activeTemplateId, setActiveTemplateId] = useState('')
  const [studentNumber, setStudentNumber] = useState('')
  const [reviewNote, setReviewNote] = useState('')
  const [brandingBusy, setBrandingBusy] = useState(false)
  const [verifications, setVerifications] = useState<Record<string, ApiDocumentVerification>>({})
  const [verificationBusyId, setVerificationBusyId] = useState('')
  const [lifecycleAction, setLifecycleAction] = useState<{ document: ApiIssuedDocument; kind: 'revoke' | 'reissue' } | null>(null)
  const [lifecycleReason, setLifecycleReason] = useState('')
  const [replacementTemplateId, setReplacementTemplateId] = useState('')
  const [lifecycleBusy, setLifecycleBusy] = useState(false)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const [refreshKey, setRefreshKey] = useState(0)
  useEffect(() => {
    void Promise.all([admissionsApi.documentTemplates(), admissionsApi.issuedDocuments()])
      .then(([templatePage, issuedPage]) => { setTemplates(templatePage.content); setIssued(issuedPage.content); setError('') })
      .catch((reason: unknown) => setError(messageOf(reason)))
  }, [refreshKey])
  const selectedTemplate = templates?.find((template) => template.id === activeTemplateId)
  const templateEditable = canWrite && (!selectedTemplate
    || ['DRAFT', 'CHANGES_REQUESTED'].includes(selectedTemplate.status))
  const previewTemplate = editing.bodyText !== undefined ? editing : selectedTemplate ?? templateDefaults

  const saveDraft = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!templateEditable) return
    setBusy(true)
    try {
      const payload = templatePayload(editing)
      const saved = activeTemplateId
        ? await admissionsApi.updateDocumentTemplate(activeTemplateId, payload)
        : await admissionsApi.createDocumentTemplate(payload)
      setActiveTemplateId(saved.id)
      setEditing(saved)
      setRefreshKey((value) => value + 1)
      toast.success('Draft saved.')
    } catch (reason) { setError(messageOf(reason)) } finally { setBusy(false) }
  }
  const submitForApproval = async () => {
    if (!activeTemplateId) return
    setBusy(true)
    try {
      await admissionsApi.submitDocumentTemplate(activeTemplateId)
      setRefreshKey((value) => value + 1)
      toast.success('Template submitted for independent approval.')
    } catch (reason) { setError(messageOf(reason)) } finally { setBusy(false) }
  }
  const approveTemplate = async () => {
    if (!activeTemplateId) return
    setBusy(true)
    try {
      await admissionsApi.approveDocumentTemplate(activeTemplateId, reviewNote.trim() || undefined)
      setReviewNote('')
      setRefreshKey((value) => value + 1)
      toast.success('Template approved and published.')
    } catch (reason) { setError(messageOf(reason)) } finally { setBusy(false) }
  }
  const requestTemplateChanges = async () => {
    if (!activeTemplateId || !reviewNote.trim()) return
    setBusy(true)
    try {
      await admissionsApi.requestDocumentTemplateChanges(activeTemplateId, reviewNote.trim())
      setReviewNote('')
      setRefreshKey((value) => value + 1)
      toast.success('Changes requested from the template author.')
    } catch (reason) { setError(messageOf(reason)) } finally { setBusy(false) }
  }
  const uploadBranding = async (file?: File) => {
    if (!file || brandingBusy) return
    setBrandingBusy(true)
    setError('')
    try {
      const asset = await admissionsApi.uploadDocumentBrandingAsset(file)
      setEditing((current) => ({ ...current, logoAssetId: asset.id, logoUrl: null }))
      toast.success('Branding image uploaded and attached to this draft.')
    } catch (reason) { setError(messageOf(reason)) } finally { setBrandingBusy(false) }
  }
  const issue = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!selectedTemplate || selectedTemplate.status !== 'PUBLISHED') return
    setBusy(true)
    try {
      const document = await admissionsApi.issueDocument(selectedTemplate.id, studentNumber)
      const downloaded = await downloadIssuedDocument(document)
      setStudentNumber('')
      setRefreshKey((value) => value + 1)
      if (downloaded) toast.success(`Issued ${document.reference}; PDF integrity was verified and the file downloaded.`)
    } catch (reason) { setError(messageOf(reason)) } finally { setBusy(false) }
  }
  const verifyIssue = async (document: ApiIssuedDocument) => {
    setVerificationBusyId(document.id)
    setError('')
    try {
      const result = await admissionsApi.verifyIssuedDocument(document.id)
      setVerifications((current) => ({ ...current, [document.id]: result }))
    } catch (reason) { setError(messageOf(reason)) } finally { setVerificationBusyId('') }
  }
  const submitLifecycleAction = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!lifecycleAction || !lifecycleReason.trim() || lifecycleBusy) return
    setLifecycleBusy(true)
    setError('')
    try {
      if (lifecycleAction.kind === 'revoke') {
        await admissionsApi.revokeIssuedDocument(lifecycleAction.document.id, lifecycleReason.trim())
        toast.success('Issued document revoked.')
      } else {
        const replacement = await admissionsApi.reissueDocument(
          lifecycleAction.document.id, lifecycleReason.trim(), replacementTemplateId || undefined)
        toast.success(`Replacement issued as ${replacement.reference}.`)
      }
      setLifecycleAction(null)
      setLifecycleReason('')
      setReplacementTemplateId('')
      setRefreshKey((value) => value + 1)
    } catch (reason) { setError(messageOf(reason)) } finally { setLifecycleBusy(false) }
  }

  return <section className="live-library-page official-documents-page">
    <header className="live-module-heading live-module-heading-actions-only"><Button variant="outline" onClick={() => window.print()}><Printer size={15} /> Print preview</Button></header>
    {error && <ErrorState title="Document action failed" description={error} onRetry={() => setRefreshKey((value) => value + 1)} />}
    <div className="document-workspace">
      <Card className="document-editor">
        <div className="live-table-heading"><div><h2>Template designer</h2><p>Use placeholders: {'{{studentName}}'}, {'{{studentNumber}}'}, {'{{issuedDate}}'}, {'{{documentReference}}'}.</p></div><Button variant="outline" size="sm" disabled={!canWrite} onClick={() => { const current = templates?.find((template) => template.id === activeTemplateId); setActiveTemplateId(''); setEditing(current ?? templateDefaults) }}>New version</Button></div>
        <label className="document-select-label">Saved templates<select value={activeTemplateId} onChange={(event) => { const id = event.target.value; setActiveTemplateId(id); const template = templates?.find((row) => row.id === id); if (template) setEditing(template) }}><option value="">New template / version</option>{templates?.map((template) => <option key={template.id} value={template.id}>{template.name} · v{template.version} · {template.status}</option>)}</select></label>
        <form className="document-form" onSubmit={saveDraft}>
          <div className="live-form-grid"><Field label="Template key" value={editing.templateKey ?? ''} disabled={!templateEditable || Boolean(selectedTemplate)} onChange={(value) => setEditing((current) => ({ ...current, templateKey: value }))} required /><Field label="Template name" value={editing.name ?? ''} disabled={!templateEditable} onChange={(value) => setEditing((current) => ({ ...current, name: value }))} required /><Field label="Document title" value={editing.documentTitle ?? ''} disabled={!templateEditable} onChange={(value) => setEditing((current) => ({ ...current, documentTitle: value }))} required /><Field label="Institution name" value={editing.institutionName ?? ''} disabled={!templateEditable} onChange={(value) => setEditing((current) => ({ ...current, institutionName: value }))} required /><Field label="Address / contact" value={editing.institutionAddress ?? ''} disabled={!templateEditable} onChange={(value) => setEditing((current) => ({ ...current, institutionAddress: value }))} /><Field label="Header line" value={editing.headerText ?? ''} disabled={!templateEditable} onChange={(value) => setEditing((current) => ({ ...current, headerText: value }))} /><Field label="Signature label" value={editing.signatureLabel ?? ''} disabled={!templateEditable} onChange={(value) => setEditing((current) => ({ ...current, signatureLabel: value }))} required /><Field label="Footer line" value={editing.footerText ?? ''} disabled={!templateEditable} onChange={(value) => setEditing((current) => ({ ...current, footerText: value }))} /></div>
          <label className="live-field">Institution branding image (PNG or JPEG, max 2 MB)
            <input type="file" accept="image/png,image/jpeg" disabled={!templateEditable || brandingBusy}
              onChange={(event) => void uploadBranding(event.target.files?.[0])} />
            {editing.logoAssetId && <small>Saved asset attached: {maskDatabaseId(editing.logoAssetId)}</small>}
          </label>
          <label className="document-body-label">Document body<textarea value={editing.bodyText ?? ''} disabled={!templateEditable} onChange={(event) => setEditing((current) => ({ ...current, bodyText: event.target.value }))} rows={8} required maxLength={10000} /></label>
          <div className="document-editor-actions">
            {templateEditable
              && <Button type="submit" loading={busy || brandingBusy}>Save draft</Button>}
            {canWrite && selectedTemplate?.status === 'DRAFT'
              && <Button type="button" variant="outline" disabled={busy} onClick={() => void submitForApproval()}>Submit for approval</Button>}
            {canApprove && selectedTemplate?.status === 'PENDING_APPROVAL' && <>
              <label className="live-field">Review note<textarea value={reviewNote} onChange={(event) => setReviewNote(event.target.value)} rows={2} maxLength={1000} placeholder="Optional approval note or required changes reason" /></label>
              <Button type="button" disabled={busy} onClick={() => void approveTemplate()}>Approve and publish</Button>
              <Button type="button" variant="outline" disabled={busy || !reviewNote.trim()} onClick={() => void requestTemplateChanges()}>Request changes</Button>
            </>}
            {!canWrite && !canApprove && <small>Document editing and approval require separate document permissions.</small>}
          </div>
        </form>
      </Card>
      <div className="document-preview-column">
        <DocumentPreview template={previewTemplate} studentName="Sample Student" studentNumber="STU-0001" reference="DOC-PREVIEW" />
        {canWrite && <Card className="document-issue-card"><form onSubmit={issue}><strong>Issue official PDF</strong><p>Select a published version, enter the student number, and generate a logged PDF.</p><select value={activeTemplateId} onChange={(event) => setActiveTemplateId(event.target.value)} required><option value="">Select published template</option>{templates?.filter((template) => template.status === 'PUBLISHED').map((template) => <option key={template.id} value={template.id}>{template.name} · v{template.version}</option>)}</select><input value={studentNumber} onChange={(event) => setStudentNumber(event.target.value)} placeholder="Student number" required /><Button type="submit" loading={busy} disabled={!selectedTemplate || selectedTemplate.status !== 'PUBLISHED'}><FileText size={14} /> Issue and download PDF</Button></form></Card>}
      </div>
    </div>
    {lifecycleAction && <Card className="document-lifecycle-form">
      <form onSubmit={(event) => void submitLifecycleAction(event)}>
        <div className="live-table-heading"><div><h2>{lifecycleAction.kind === 'revoke' ? 'Revoke issued document' : 'Reissue official document'}</h2>
          <p>{lifecycleAction.document.reference} · {lifecycleAction.document.studentName}</p></div>
          <Button type="button" variant="outline" onClick={() => setLifecycleAction(null)}>Cancel</Button>
        </div>
        <label className="live-field">Reason<textarea value={lifecycleReason} onChange={(event) => setLifecycleReason(event.target.value)} maxLength={1000} rows={3} required /></label>
        {lifecycleAction.kind === 'reissue' && <label className="live-field">Replacement published template (optional)
          <select value={replacementTemplateId} onChange={(event) => setReplacementTemplateId(event.target.value)}>
            <option value="">Use latest published version of the original template</option>
            {templates?.filter((template) => template.status === 'PUBLISHED').map((template) =>
              <option key={template.id} value={template.id}>{template.name} · v{template.version}</option>)}
          </select>
        </label>}
        <Button type="submit" loading={lifecycleBusy} disabled={!lifecycleReason.trim()}>
          {lifecycleAction.kind === 'revoke' ? 'Revoke document' : 'Issue replacement and revoke original'}
        </Button>
      </form>
    </Card>}
    <Card className="live-table-card document-issued-table"><div className="live-table-heading"><div><h2>Issued document register</h2><p>Issuance records are stored with the published template version and student identity snapshot.</p></div><Button variant="outline" size="sm" className="print-action" onClick={() => window.print()}><Printer size={14} /> Print register</Button></div>
      {!issued ? <TableSkeleton rows={4} columns={7} label="Loading issued documents" /> : <div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Reference</th><th>Document snapshot</th><th>Student</th><th>Issued</th><th>Status</th><th>Integrity</th><th>Actions</th></tr></thead><tbody>{issued.length === 0 ? <TableEmptyRow colSpan={7} message="No official documents have been issued." /> : issued.map((document) => {
        const verification = verifications[document.id]
        return <tr key={document.id}>
          <td>{document.reference}<small>SHA-256 {document.sha256Hash ?? 'unavailable'}</small>
            <small>{document.fileSize?.toLocaleString() ?? 'Size unavailable'} bytes</small></td>
          <td>{document.documentTitleSnapshot}<small>{document.templateName} · v{document.templateVersion} · {document.institutionNameSnapshot}</small></td>
          <td>{document.studentName}<small>{document.studentNumber}</small></td>
          <td>{new Date(document.issuedAt).toLocaleString()}</td>
          <td><Badge tone={document.status === 'ACTIVE' ? 'success' : 'danger'}>{document.status}</Badge>
            {document.revocationReason && <small>{document.revocationReason}</small>}
            {document.reissuedDocumentId && <small>Replacement record: {maskDatabaseId(document.reissuedDocumentId)}</small>}
          </td>
          <td>{verification
            ? <><Badge tone={verification.integrityStatus === 'VERIFIED' ? 'success' : 'danger'}>{verification.integrityStatus}</Badge>
              <small>Recorded {verification.recordedSha256 ?? 'unavailable'} · retrieved {verification.actualSha256}</small></>
            : <span>Not checked</span>}</td>
          <td><TableRowActions actions={[
            { label: 'Verify document integrity', icon: ShieldCheck, tone: 'info', disabled: Boolean(verificationBusyId), onClick: () => void verifyIssue(document) },
            { label: 'Download issued document', icon: ArrowDownToLine, disabled: document.status !== 'ACTIVE', onClick: () => void downloadIssuedDocument(document) },
            ...(canWrite && document.status === 'ACTIVE' ? [
              { label: 'Revoke document', icon: Ban, tone: 'danger' as const, onClick: () => { setLifecycleAction({ document, kind: 'revoke' }); setLifecycleReason('') } },
              { label: 'Reissue document', icon: RotateCcw, tone: 'warning' as const, onClick: () => { setLifecycleAction({ document, kind: 'reissue' }); setLifecycleReason('') } },
            ] : []),
          ]} /></td>
        </tr>
      })}</tbody></table></div>}
      {Object.values(verifications).map((verification) => verification.integrityStatus === 'FAILED' && <p key={verification.reference} className="settings-form-message settings-form-error" role="alert">
        Integrity verification failed for {verification.reference}. Do not distribute this file.
      </p>)}
    </Card>
  </section>
}

function DocumentPreview({ template, studentName, studentNumber, reference }: { template: Partial<ApiDocumentTemplate>; studentName: string; studentNumber: string; reference: string }) {
  const [logoUrl, setLogoUrl] = useState('')
  const [logoError, setLogoError] = useState('')
  useEffect(() => {
    let active = true
    let objectUrl = ''
    setLogoUrl('')
    setLogoError('')
    if (!template.logoAssetId) return () => { active = false }
    void admissionsApi.documentBrandingAssetFile(template.logoAssetId)
      .then((file) => {
        if (!active) return
        objectUrl = URL.createObjectURL(file)
        setLogoUrl(objectUrl)
      })
      .catch((reason: unknown) => { if (active) setLogoError(messageOf(reason)) })
    return () => {
      active = false
      if (objectUrl) URL.revokeObjectURL(objectUrl)
    }
  }, [template.logoAssetId])
  const body = renderBody(template.bodyText ?? '', { studentName, studentNumber, issuedDate: new Date().toLocaleDateString(), documentReference: reference })
  return <article className="official-document-preview">
    <header>{logoUrl ? <img src={logoUrl} alt={`${template.institutionName ?? 'Institution'} logo`} className="document-branding-image" />
      : <span className="document-monogram">{(template.institutionName ?? 'IN').split(/\s+/).slice(0, 2).map((part) => part[0]).join('').toUpperCase()}</span>}
      <div><strong>{template.institutionName || 'Institution name'}</strong><small>{template.institutionAddress || 'Institution address and contact'}</small><small>{template.headerText || 'Office / department'}</small>
        {logoError && <small role="status">Saved branding image could not be loaded.</small>}</div></header>
    <div className="document-rule" /><div className="document-reference-line">REFERENCE: {reference}</div><h2>{template.documentTitle || 'OFFICIAL DOCUMENT TITLE'}</h2>
    <div className="document-preview-body">{body.split('\n').map((line, index) => <p key={index}>{line || '\u00a0'}</p>)}</div>
    <div className="document-signature"><span /><strong>{template.signatureLabel || 'Authorized signatory'}</strong></div>
    <footer>{template.footerText || 'Official TIMS institution document'}<span>© {new Date().getFullYear()} TIMS · Page 1 of 1</span></footer>
  </article>
}

async function downloadIssuedDocument(issue: ApiIssuedDocument): Promise<boolean> {
  try {
    const blob = await admissionsApi.downloadIssuedDocument(issue.id)
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `${issue.reference}.pdf`
    document.body.appendChild(link)
    link.click()
    link.remove()
    window.setTimeout(() => URL.revokeObjectURL(url), 0)
    return true
  } catch (reason) {
    toast.error(reason instanceof Error ? reason.message : 'The issued PDF could not be downloaded.')
    return false
  }
}


function renderBody(template: string, values: Record<string, string>) {
  return template.replace(/\{\{(studentName|studentNumber|issuedDate|documentReference)\}\}/g, (_match, key: string) => values[key] ?? '')
}

async function importCatalogue(file: File, onImported: () => void, onProgress: (progress: ImportProgress) => void): Promise<boolean> {
  try {
    const extension = file.name.toLowerCase().split('.').pop()
    if (extension !== 'csv' && extension !== 'xlsx') {
      throw new Error('Only CSV and XLSX catalogue files are supported.')
    }
    const rows = await (extension === 'csv'
      ? new Promise<Record<string, unknown>[]>((resolve, reject) => Papa.parse<Record<string, unknown>>(file, {
        header: true, skipEmptyLines: true, transformHeader: (header) => header.trim().toLowerCase(),
        complete: (result) => result.errors.length ? reject(new Error(result.errors[0].message)) : resolve(result.data),
      }))
      : file.arrayBuffer().then((buffer) => {
        const workbook = XLSX.read(buffer, { type: 'array' })
        const sheet = workbook.Sheets[workbook.SheetNames[0]]
        return XLSX.utils.sheet_to_json<Record<string, unknown>>(sheet, { defval: '' }).map((row) =>
          Object.fromEntries(Object.entries(row).map(([key, value]) => [key.trim().toLowerCase(), value])))
      }))
    if (!rows.length || rows.length > 500) throw new Error('Choose a file with 1 to 500 catalogue rows.')
    const fileBarcodes = new Set<string>()
    const fileDuplicateReasons: string[] = []
    const normalized = rows.map((row, index) => {
      const title = String(row.title ?? '').trim()
      const author = String(row.author ?? '').trim()
      if (!title || !author) throw new Error(`Row ${index + 2} must include title and author.`)
      const isbn = String(row.isbn ?? '').trim()
      const publisher = String(row.publisher ?? '').trim()
      const subject = String(row.subject ?? '').trim()
      if (title.length > 240 || author.length > 160 || isbn.length > 20
        || publisher.length > 160 || subject.length > 120) {
        throw new Error(`Row ${index + 2} contains a value longer than the catalogue allows.`)
      }
      const publicationYear = row.publicationyear ? Number(row.publicationyear) : undefined
      if (publicationYear !== undefined && (!Number.isInteger(publicationYear) || publicationYear < 1000 || publicationYear > 9999)) {
        throw new Error(`Row ${index + 2} has an invalid publication year.`)
      }
      const requestedBarcodes = String(row.barcodes ?? row.barcode ?? '').split(/[;,]/).map((value) => value.trim()).filter(Boolean)
      if (requestedBarcodes.some((barcode) => barcode.length > 50)) {
        throw new Error(`Row ${index + 2} contains a barcode longer than 50 characters.`)
      }
      const location = String(row.location ?? 'Main Library').trim()
      if (!location || location.length > 100) {
        throw new Error(`Row ${index + 2} must include a location of at most 100 characters.`)
      }
      const barcodes = requestedBarcodes.filter((barcode) => {
        const key = barcode.toLowerCase()
        if (fileBarcodes.has(key)) {
          fileDuplicateReasons.push(`Row ${index + 2}: barcode ${barcode} is duplicated in this file`)
          return false
        }
        fileBarcodes.add(key)
        return true
      })
      return { title, author, isbn, subject, publisher, publicationYear,
        barcodes, hadBarcodes: requestedBarcodes.length > 0, location }
    })
    if (fileBarcodes.size > 500) throw new Error('Import no more than 500 catalogue copies per batch.')
    onProgress({ percentage: 0, label: 'Checking existing catalogue records', detail: `${normalized.length} rows validated` })
    const existingTitles = await fetchAllPages((page) => admissionsApi.libraryCatalogue('', page, 100))
    const titlesByIsbn = new Map<string, ApiLibraryCatalogue>()
    for (const item of existingTitles) {
      if (item.isbn) titlesByIsbn.set(item.isbn.trim().toLowerCase(), item)
    }
    const allBarcodes = [...fileBarcodes]
    const existingBarcodes = new Set(allBarcodes.length
      ? (await admissionsApi.checkLibraryDuplicateBarcodes(allBarcodes)).existingBarcodes
      : [])
    let titles = 0
    let copies = 0
    let skipped = fileDuplicateReasons.length
    const skippedReasons = [...fileDuplicateReasons]
    const failures: string[] = []
    const reportProgress = (index: number) => onProgress({
      percentage: ((index + 1) / normalized.length) * 100,
      label: 'Creating catalogue records',
      detail: `${index + 1} of ${normalized.length} rows processed`,
    })
    for (let index = 0; index < normalized.length; index++) {
      const row = normalized[index]
      try {
        const isbnKey = row.isbn.toLowerCase()
        const existingTitle = isbnKey ? titlesByIsbn.get(isbnKey) : undefined
        if (row.hadBarcodes && row.barcodes.length === 0) {
          skippedReasons.push(`Row ${index + 2}: all barcodes were duplicates in this file`)
          reportProgress(index)
          continue
        }
        const newBarcodes = row.barcodes.filter((barcode) => !existingBarcodes.has(barcode.toLowerCase()))
        if (row.hadBarcodes && newBarcodes.length === 0) {
          skipped += row.barcodes.length
          skippedReasons.push(`Row ${index + 2}: all barcodes already exist in the catalogue`)
          reportProgress(index)
          continue
        }
        if (!row.hadBarcodes && existingTitle) {
          skipped++
          skippedReasons.push(`Row ${index + 2}: ISBN ${row.isbn} already exists; no new copy was supplied`)
          reportProgress(index)
          continue
        }
        let item = existingTitle
        if (!item) {
          item = await admissionsApi.createLibraryTitle({
            title: row.title,
            author: row.author,
            isbn: row.isbn || undefined,
            publisher: row.publisher || undefined,
            subject: row.subject || undefined,
            publicationYear: row.publicationYear,
          })
          titles++
          if (isbnKey) titlesByIsbn.set(isbnKey, item)
        }
        for (const barcode of newBarcodes) {
          try {
            await admissionsApi.addLibraryCopy(item.id, { barcode, location: row.location })
            copies++
          } catch (reason) {
            if (messageOf(reason).toLowerCase().includes('barcode is already in use')) {
              skipped++
              skippedReasons.push(`Row ${index + 2}: barcode ${barcode} already exists in the catalogue`)
            } else {
              failures.push(`Row ${index + 2}, barcode ${barcode}: ${messageOf(reason)}`)
            }
          }
        }
      } catch (reason) {
        failures.push(`Row ${index + 2}: ${messageOf(reason)}`)
      }
      reportProgress(index)
    }
    if (titles || copies) onImported()
    const skippedDetail = skippedReasons.length ? ` ${skippedReasons.slice(0, 3).join(' | ')}` : ''
    const summary = `${titles} new title(s), ${copies} copies added, ${skipped} duplicate row/copy item(s) skipped.${skippedDetail}${failures.length ? ` ${failures.length} row(s) need review: ${failures.slice(0, 3).join(' | ')}` : ''}`
    if (failures.length) toast.error(summary)
    else toast.success(summary)
    return true
  } catch (reason) {
    toast.error(messageOf(reason))
    return false
  }
}

async function fetchAllPages<T>(load: (page: number) => Promise<ApiPage<T>>) {
  const first = await load(0)
  const rows = [...first.content]
  for (let page = 1; page < first.totalPages; page++) rows.push(...(await load(page)).content)
  return rows
}

function templatePayload(template: Partial<ApiDocumentTemplate>): ApiDocumentTemplatePayload {
  return {
    templateKey: template.templateKey ?? templateDefaults.templateKey,
    name: template.name ?? templateDefaults.name,
    documentTitle: template.documentTitle ?? templateDefaults.documentTitle,
    institutionName: template.institutionName ?? templateDefaults.institutionName,
    institutionAddress: template.institutionAddress ?? null,
    logoUrl: template.logoUrl ?? null,
    logoAssetId: template.logoAssetId ?? null,
    headerText: template.headerText ?? null,
    bodyText: template.bodyText ?? templateDefaults.bodyText,
    signatureLabel: template.signatureLabel ?? templateDefaults.signatureLabel,
    footerText: template.footerText ?? null,
  }
}

function Field({ label, name, value, onChange, required, disabled, type = 'text' }: {
  label: string; name?: string; value?: string; onChange?: (value: string) => void; required?: boolean; disabled?: boolean; type?: string
}) {
  return <label className="live-field">{label}<input name={name} type={type} value={value} onChange={onChange ? (event) => onChange(event.target.value) : undefined} required={required} disabled={disabled} /></label>
}

function messageOf(reason: unknown) {
  return reason instanceof Error ? reason.message : 'The request could not be completed.'
}

function formatMoney(amount: number, currency: string) {
  return new Intl.NumberFormat(undefined, { style: 'currency', currency }).format(amount)
}
