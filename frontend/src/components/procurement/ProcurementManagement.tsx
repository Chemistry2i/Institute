import { useEffect, useState, type FormEvent, type ReactNode } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import { Archive, Boxes, Building2, ClipboardCheck, ClipboardList, Copy, CreditCard, FileText, History, LayoutDashboard, PackageCheck, Pencil, Power, Plus, RefreshCw, Send, ShieldCheck, Truck, Wrench } from 'lucide-react'
import toast from 'react-hot-toast'
import { promptInput } from '../../lib/alerts'
import { maskDatabaseId } from '../../lib/formatters'

async function copyToClipboard(value: string, label: string) {
  try {
    await navigator.clipboard.writeText(value)
    toast.success(`Copied ${label}`)
  } catch {
    toast.error(`Could not copy ${label}.`)
  }
}
import {
  admissionsApi,
  type ApiAssetAssignment,
  type ApiProcurementAsset,
  type ApiProcurementAssetStatus,
  type ApiProcurementCampusOption,
  type ApiProcurementDepartmentOption,
  type ApiProcurementInventoryItem,
  type ApiProcurementOverview,
  type ApiProcurementPurchaseOrder,
  type ApiProcurementRequisition,
  type ApiProcurementStaffOption,
  type ApiProcurementStockMovement,
  type ApiProcurementSupplier,
} from '../../admissions-api'
import { useAppContext } from '../../app-context'
import { Badge, Button, Card, ContentSkeleton, ErrorState, KpiCard, OverviewSkeleton, SortableTableHeader, sortTableRows, TableEmptyRow, TableRowActions, type TableSortDirection } from '../shared/ui'
import { ModalShell } from '../shared/ModuleWorkspace'
import { SupplierInvoiceWorkspace } from '../finance/SupplierInvoiceWorkspace'
import { PhoneNumberInput } from '../shared/PhoneNumberInput'

type Section = 'overview'|'requisitions'|'suppliers'|'invoices'|'inventory'|'assets'
type LineDraft = { inventoryItemId: string; itemDescription: string; quantity: string; unitOfMeasure: string; estimatedUnitCost: string }
type Dialog =
  | { kind: 'supplier'; row?: ApiProcurementSupplier }
  | { kind: 'requisition'; row?: ApiProcurementRequisition }
  | { kind: 'decision'; row: ApiProcurementRequisition }
  | { kind: 'purchase-order'; row: ApiProcurementRequisition }
  | { kind: 'receipt'; row: ApiProcurementPurchaseOrder }
  | { kind: 'inventory'; row?: ApiProcurementInventoryItem }
  | { kind: 'movement'; row: ApiProcurementInventoryItem }
  | { kind: 'movements'; row: ApiProcurementInventoryItem }
  | { kind: 'asset'; row?: ApiProcurementAsset }
  | { kind: 'asset-assign'; row: ApiProcurementAsset }
  | { kind: 'quotation-compare'; row: ApiProcurementRequisition }

const links: Array<{ key: Section; label: string; href: string; icon: typeof LayoutDashboard }> = [
  { key: 'overview', label: 'Overview', href: '/procurement', icon: LayoutDashboard },
  { key: 'requisitions', label: 'Requisitions & orders', href: '/procurement/requisitions', icon: ClipboardList },
  { key: 'suppliers', label: 'Suppliers', href: '/procurement/suppliers', icon: Truck },
  { key: 'invoices', label: 'Supplier invoices', href: '/procurement/invoices', icon: FileText },
  { key: 'inventory', label: 'Inventory & stores', href: '/procurement/inventory', icon: Boxes },
  { key: 'assets', label: 'Asset register', href: '/procurement/assets', icon: Archive },
]

const emptyLine = (): LineDraft => ({
  inventoryItemId: '', itemDescription: '', quantity: '1', unitOfMeasure: 'each', estimatedUnitCost: '0',
})

function sectionFor(path: string): Section {
  if (path.endsWith('/requisitions')) return 'requisitions'
  if (path.endsWith('/suppliers')) return 'suppliers'
  if (path.endsWith('/invoices')) return 'invoices'
  if (path.endsWith('/inventory')) return 'inventory'
  if (path.endsWith('/assets')) return 'assets'
  return 'overview'
}

function errorText(error: unknown, fallback: string) {
  return error instanceof Error ? error.message : fallback
}

function display(value: string) {
  return value.replace(/_/g, ' ').toLowerCase().replace(/^\w/, (letter) => letter.toUpperCase())
}

function dateToday() {
  const date = new Date()
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
}

function StatusBadge({ status }: { status: string }) {
  const tone = ['ACTIVE', 'APPROVED', 'RECEIVED', 'IN_SERVICE'].includes(status) ? 'success'
    : ['REJECTED', 'DISPOSED', 'SUSPENDED', 'CANCELLED'].includes(status) ? 'danger'
      : ['SUBMITTED', 'PARTIALLY_RECEIVED', 'PENDING_REVIEW', 'UNDER_REPAIR'].includes(status) ? 'warning' : 'neutral'
  return <Badge tone={tone}>{display(status)}</Badge>
}

function SectionCard({ title, children }: { title: string; children: ReactNode }) {
  return <Card className="module-table-card">
    <div className="table-card-head"><div className="module-title"><div className="module-title-icon"><Boxes size={16} /></div><h4>{title}</h4></div></div>
    {children}
  </Card>
}

function selectField(form: FormData, key: string) {
  return String(form.get(key) ?? '')
}

function optional(value: string) {
  return value.trim() || null
}

function useSortedRows<T>(rows: T[], initialKey: string, valueFor: (row: T, key: string) => string | number | null | undefined) {
  const [sortKey, setSortKey] = useState(initialKey)
  const [direction, setDirection] = useState<TableSortDirection>('ascending')
  const sortBy = (key: string) => {
    if (key === sortKey) setDirection((current) => current === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(key); setDirection('ascending') }
  }
  return { sortKey, direction, sortBy, sorted: sortTableRows(rows, (row) => valueFor(row, sortKey), direction) }
}

export function ProcurementManagement() {
  const { can } = useAppContext()
  const { pathname } = useLocation()
  const navigate = useNavigate()
  const section = sectionFor(pathname)
  const canRead = can('procurement.view')
  const canManage = can('procurement.manage')
  const canApprove = can('procurement.approve') || can('approval.act')
  const canReceive = can('procurement.receive')
  const canMoveStock = can('procurement.stock')
  const canManageAssets = can('procurement.assets')
  const [overview, setOverview] = useState<ApiProcurementOverview | null>(null)
  const [suppliers, setSuppliers] = useState<ApiProcurementSupplier[]>([])
  const [requisitions, setRequisitions] = useState<ApiProcurementRequisition[]>([])
  const [orders, setOrders] = useState<ApiProcurementPurchaseOrder[]>([])
  const [inventory, setInventory] = useState<ApiProcurementInventoryItem[]>([])
  const [assets, setAssets] = useState<ApiProcurementAsset[]>([])
  const [assetAssignments, setAssetAssignments] = useState<ApiAssetAssignment[]>([])
  const [departments, setDepartments] = useState<ApiProcurementDepartmentOption[]>([])
  const [campuses, setCampuses] = useState<ApiProcurementCampusOption[]>([])
  const [staff, setStaff] = useState<ApiProcurementStaffOption[]>([])
  const [currency, setCurrency] = useState('USD')
  const [movements, setMovements] = useState<ApiProcurementStockMovement[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)
  const [dialog, setDialog] = useState<Dialog | null>(null)

  useEffect(() => {
    if (!canRead) return
    let active = true
    setLoading(true)
    setError('')
    void Promise.all([
      admissionsApi.procurementOverview(), admissionsApi.procurementSuppliers(),
      admissionsApi.procurementRequisitions(), admissionsApi.procurementPurchaseOrders(),
      admissionsApi.procurementInventory(), admissionsApi.procurementAssets(),
      admissionsApi.procurementDepartments(), admissionsApi.procurementCampuses(),
      admissionsApi.procurementStaff(), admissionsApi.procurementCurrency(),
      admissionsApi.procurementAssetAssignments().catch(() => [] as ApiAssetAssignment[]),
    ]).then(([overviewRow, supplierRows, requisitionRows, orderRows, itemRows, assetRows,
      departmentRows, campusRows, staffRows, currencyRow, assignmentRows]) => {
      if (!active) return
      setOverview(overviewRow); setSuppliers(supplierRows); setRequisitions(requisitionRows)
      setOrders(orderRows); setInventory(itemRows); setAssets(assetRows); setAssetAssignments(assignmentRows)
      setDepartments(departmentRows); setCampuses(campusRows); setStaff(staffRows)
      setCurrency(currencyRow.code)
    }).catch((caught) => {
      if (active) setError(errorText(caught, 'Procurement records could not be loaded.'))
    }).finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [canRead, reloadKey])

  useEffect(() => {
    if (!dialog || dialog.kind !== 'movements') {
      setMovements([])
      return
    }
    let active = true
    void admissionsApi.procurementStockMovements(dialog.row.id)
      .then((rows) => { if (active) setMovements(rows) })
      .catch((caught) => { if (active) toast.error(errorText(caught, 'Stock history could not be loaded.')) })
    return () => { active = false }
  }, [dialog])

  const refresh = () => setReloadKey((key) => key + 1)
  const closeDialog = () => setDialog(null)
  const perform = async (action: () => Promise<unknown>, success: string) => {
    try {
      await action()
      toast.success(success)
      closeDialog()
      refresh()
    } catch (caught) {
      toast.error(errorText(caught, 'The procurement action could not be completed.'))
    }
  }

  const changeSupplierStatus = (row: ApiProcurementSupplier, status: ApiProcurementSupplier['status']) =>
    void perform(() => admissionsApi.changeProcurementSupplierStatus(row.id, status),
      `Supplier status changed to ${display(status)}.`)

  const changeInventoryStatus = (row: ApiProcurementInventoryItem) =>
    void perform(() => admissionsApi.updateProcurementInventoryItem(row.id, {
      itemCode: row.itemCode, name: row.name, category: row.category, unitOfMeasure: row.unitOfMeasure,
      campusId: row.campusId, reorderLevel: row.reorderLevel, active: !row.active,
    }), `Inventory item ${row.active ? 'deactivated' : 'activated'}.`)

  const changeAssetStatus = (row: ApiProcurementAsset, status: ApiProcurementAssetStatus) => {
    void perform(() => admissionsApi.changeProcurementAssetStatus(row.id, status),
      `Asset status changed to ${display(status)}.`)
  }

  if (!canRead) return <Card className="permission-empty"><h2>Permission required</h2>
    <p>Your role does not have access to procurement and inventory records.</p></Card>

  return <div className="procurement-workspace module-workspace">
    <div className="module-toolbar">
      <nav className="staff-workspace-nav scholarship-tabs" aria-label="Procurement sections">
        {links.map(({ key, label, href, icon: Icon }) => <a key={key} className={section === key ? 'active' : ''}
          href={href} onClick={(event) => { event.preventDefault(); navigate(href) }}><Icon size={15} />{label}</a>)}
      </nav>
      <div className="toolbar-actions">
        <Button type="button" variant="outline" size="sm" disabled={loading} onClick={refresh}><RefreshCw size={14} /> Refresh</Button>
        {canManage && section === 'suppliers' && <Button type="button" size="sm" onClick={() => setDialog({ kind: 'supplier' })}><Plus size={14} /> Add supplier</Button>}
        {canManage && section === 'requisitions' && <Button type="button" size="sm" onClick={() => setDialog({ kind: 'requisition' })}><Plus size={14} /> New requisition</Button>}
        {canManage && section === 'inventory' && <Button type="button" size="sm" onClick={() => setDialog({ kind: 'inventory' })}><Plus size={14} /> Add item</Button>}
        {canManageAssets && section === 'assets' && <Button type="button" size="sm" onClick={() => setDialog({ kind: 'asset' })}><Plus size={14} /> Register asset</Button>}
      </div>
    </div>
    {loading ? section === 'overview' ? <OverviewSkeleton label="Loading procurement overview" /> : <Card><ContentSkeleton label="Loading procurement records" /></Card> :
      error ? <ErrorState title="Procurement unavailable" description={error} onRetry={refresh} /> :
      section === 'overview' ? <Overview overview={overview} requisitions={requisitions} orders={orders}
        inventory={inventory} assets={assets} suppliers={suppliers} campuses={campuses}
        departments={departments} onNavigate={navigate} /> :
      section === 'suppliers' ? <SuppliersTable rows={suppliers} canManage={canManage}
        onEdit={(row) => setDialog({ kind: 'supplier', row })}
        onStatus={changeSupplierStatus} /> :
      section === 'invoices' ? <SupplierInvoiceWorkspace canManage={canManage} canApprove={canApprove} /> :
      section === 'requisitions' ? <RequisitionSection rows={requisitions} orders={orders} suppliers={suppliers}
        departments={departments}
        canManage={canManage} canApprove={canApprove} canReceive={canReceive}
        onEdit={(row) => setDialog({ kind: 'requisition', row })}
        onSubmit={(row) => void perform(() => admissionsApi.submitProcurementRequisition(row.id), 'Requisition submitted for approval.')}
        onDecision={(row) => setDialog({ kind: 'decision', row })}
        onOrder={(row) => setDialog({ kind: 'purchase-order', row })}
        onCompare={(row) => setDialog({ kind: 'quotation-compare', row })}
        onReceive={(row) => setDialog({ kind: 'receipt', row })} /> :
      section === 'inventory' ? <InventoryTable rows={inventory} campuses={campuses} canManage={canManage} canMoveStock={canMoveStock}
        onEdit={(row) => setDialog({ kind: 'inventory', row })}
        onStatus={changeInventoryStatus}
        onMovement={(row) => setDialog({ kind: 'movement', row })}
        onHistory={(row) => setDialog({ kind: 'movements', row })} /> :
      <AssetsTable rows={assets} campuses={campuses} departments={departments} staff={staff}
        assignments={assetAssignments} canManage={canManageAssets} onEdit={(row) => setDialog({ kind: 'asset', row })}
        onAssign={(row) => setDialog({ kind: 'asset-assign', row })}
        onReturn={(assignment) => void perform(() => admissionsApi.returnProcurementAsset(assignment.id), 'Asset returned from custodian.')}
        onStatus={changeAssetStatus} />}
    {section === 'requisitions' && !loading && !error && (
      <ProcurementPlanningAndPaymentsPanel departments={departments} currency={currency} canManage={canManage} canApprove={canApprove} />
    )}
    {dialog && <DialogView dialog={dialog} close={closeDialog} perform={perform} departments={departments}
      campuses={campuses} staff={staff} currency={currency} inventory={inventory}
      suppliers={suppliers.filter((row) => row.status === 'ACTIVE'
        && (!row.complianceExpiresOn || row.complianceExpiresOn >= dateToday()))}
      movements={movements} />}
  </div>
}

function Overview({ overview, requisitions, orders, inventory, assets, suppliers, campuses, departments, onNavigate }: {
  overview: ApiProcurementOverview | null; requisitions: ApiProcurementRequisition[]
  orders: ApiProcurementPurchaseOrder[]; inventory: ApiProcurementInventoryItem[]
  assets: ApiProcurementAsset[]; suppliers: ApiProcurementSupplier[]
  campuses: ApiProcurementCampusOption[]; departments: ApiProcurementDepartmentOption[]
  onNavigate: (path: string) => void
}) {
  if (!overview) return null
  const now = new Date()
  const today = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`
  const overdueOrders = orders.filter((row) =>
    ['ORDERED', 'PARTIALLY_RECEIVED'].includes(row.status) && row.expectedOn !== null && row.expectedOn < today)
  const actionQueue = [
    ...requisitions.filter((row) => row.status === 'SUBMITTED' || row.status === 'APPROVED').map((row) => ({
      id: `requisition-${row.id}`, workItem: row.purpose, reference: row.requisitionNumber,
      owner: departments.find((unit) => unit.id === row.departmentId)?.name ?? 'Department',
      status: row.status, target: '/procurement/requisitions', action: 'Open',
    })),
    ...suppliers.filter((row) => row.status === 'PENDING_REVIEW').map((row) => ({
      id: `supplier-${row.id}`, workItem: row.name, reference: 'Supplier review',
      owner: row.contactName, status: row.status, target: '/procurement/suppliers', action: 'Review',
    })),
  ]
  const actionSorting = useSortedRows(actionQueue, 'workItem', (row, key) =>
    (row as unknown as Record<string, string | number | null | undefined>)[key])
  const lowStockSorting = useSortedRows(inventory.filter((row) => row.lowStock), 'name', (row, key) => ({
    name: row.name, campus: campuses.find((campus) => campus.id === row.campusId)?.name,
    quantity: row.quantityOnHand, reorderLevel: row.reorderLevel,
  } as Record<string, string | number | null | undefined>)[key])
  const overdueSorting = useSortedRows(overdueOrders, 'expectedOn', (row, key) => ({
    orderNumber: row.orderNumber, expectedOn: row.expectedOn,
    supplier: suppliers.find((supplier) => supplier.id === row.supplierId)?.name, status: row.status,
  } as Record<string, string | number | null | undefined>)[key])
  const commitmentTotals = new Map<string, number>()
  orders.filter((row) => ['ORDERED', 'PARTIALLY_RECEIVED'].includes(row.status)).forEach((order) => {
    const remaining = order.lines.reduce((total, line) =>
      total + Math.max(0, line.quantity - line.receivedQuantity) * line.unitCost, 0)
    commitmentTotals.set(order.currency, (commitmentTotals.get(order.currency) ?? 0) + remaining)
  })
  const metrics = [
    { label: 'Open requisitions', value: overview.openRequisitions, detail: `${overview.approvedRequisitions} approved and awaiting order`, icon: ClipboardList, tone: 'blue' as const },
    { label: 'Purchase orders', value: overview.openPurchaseOrders, detail: 'Awaiting or partially received', icon: Truck, tone: 'purple' as const },
    { label: 'Low-stock alerts', value: overview.lowStockItems, detail: 'At or below reorder level', icon: Boxes, tone: 'amber' as const },
    { label: 'Assets in service', value: overview.trackedAssets, detail: `${overview.assetsUnderRepair} under repair`, icon: Archive, tone: 'teal' as const },
  ]
  return <>
    <div className="stats-grid module-kpi-strip scholarship-kpis procurement-kpis">{metrics.map((metric) =>
      <KpiCard key={metric.label} label={metric.label} value={String(metric.value)}
        detail={metric.detail} icon={metric.icon} tone={metric.tone} />)}</div>
    <div className="stats-grid module-kpi-strip procurement-support-metrics">
      <KpiCard label="Active suppliers" value={`${overview.activeSuppliers}`} detail={`${overview.pendingSuppliers} pending review`} tone="blue" icon={Truck} />
      <KpiCard label="Inventory catalogue" value={`${overview.inventoryItems}`} detail={`${inventory.filter((item) => item.active).length} active stock items`} tone="teal" icon={Boxes} />
      <KpiCard label="Requisitions in progress" value={`${requisitions.filter((row) => ['DRAFT', 'SUBMITTED', 'APPROVED'].includes(row.status)).length}`} detail="Drafts, approvals, and sourcing" tone="purple" icon={ClipboardList} />
      <KpiCard label="Deliveries outstanding" value={`${orders.filter((row) => ['ORDERED', 'PARTIALLY_RECEIVED'].includes(row.status)).length}`} detail="Purchase orders awaiting receipt" tone="amber" icon={PackageCheck} />
      <KpiCard label="Overdue deliveries" value={`${overdueOrders.length}`} detail="Open orders past their expected receipt date" tone={overdueOrders.length ? 'amber' : 'teal'} icon={PackageCheck} />
      {[...commitmentTotals].map(([currency, amount]) => <KpiCard key={currency} label={`${currency} open commitments`}
        value={amount.toLocaleString()} detail="Value of goods still awaiting receipt" tone="purple" icon={CreditCard} />)}
    </div>
    <div className="procurement-overview-grid">
      <SectionCard title="Action queue">
        <div className="table-responsive"><table className="data-table"><thead><tr><SortableTableHeader label="Work item" sortKey="workItem" activeSortKey={actionSorting.sortKey} direction={actionSorting.direction} onSort={actionSorting.sortBy} /><SortableTableHeader label="Reference" sortKey="reference" activeSortKey={actionSorting.sortKey} direction={actionSorting.direction} onSort={actionSorting.sortBy} /><SortableTableHeader label="Owner / department" sortKey="owner" activeSortKey={actionSorting.sortKey} direction={actionSorting.direction} onSort={actionSorting.sortBy} /><SortableTableHeader label="Status" sortKey="status" activeSortKey={actionSorting.sortKey} direction={actionSorting.direction} onSort={actionSorting.sortBy} /><th>Action</th></tr></thead><tbody>
          {actionSorting.sorted.slice(0, 9).map((row) =>
            <tr key={row.id}><td>{row.workItem}</td><td className="reference-code">{row.reference}</td><td>{row.owner}</td><td><StatusBadge status={row.status} /></td>
              <td><Button type="button" variant="ghost" size="sm" onClick={() => onNavigate(row.target)}>{row.action}</Button></td></tr>)}
          {!requisitions.some((row) => ['SUBMITTED', 'APPROVED'].includes(row.status)) && !suppliers.some((row) => row.status === 'PENDING_REVIEW')
            && <TableEmptyRow colSpan={5} message="No procurement actions are currently waiting." />}
        </tbody></table></div>
      </SectionCard>
      <SectionCard title="Stock needing attention">
        <div className="table-responsive"><table className="data-table"><thead><tr><SortableTableHeader label="Item" sortKey="name" activeSortKey={lowStockSorting.sortKey} direction={lowStockSorting.direction} onSort={lowStockSorting.sortBy} /><SortableTableHeader label="Campus" sortKey="campus" activeSortKey={lowStockSorting.sortKey} direction={lowStockSorting.direction} onSort={lowStockSorting.sortBy} /><SortableTableHeader label="On hand" sortKey="quantity" activeSortKey={lowStockSorting.sortKey} direction={lowStockSorting.direction} onSort={lowStockSorting.sortBy} /><SortableTableHeader label="Reorder at" sortKey="reorderLevel" activeSortKey={lowStockSorting.sortKey} direction={lowStockSorting.direction} onSort={lowStockSorting.sortBy} /><th>Status</th></tr></thead><tbody>
          {lowStockSorting.sorted.slice(0, 8).map((row) =>
            <tr key={row.id}><td><strong>{row.name}</strong><small>{row.itemCode} · {row.category}</small></td>
              <td>{campuses.find((campus) => campus.id === row.campusId)?.name ?? 'Campus'}</td><td>{row.quantityOnHand} {row.unitOfMeasure}</td>
              <td>{row.reorderLevel} {row.unitOfMeasure}</td><td><Badge tone="warning">Reorder</Badge></td></tr>)}
          {!inventory.some((row) => row.lowStock) && <TableEmptyRow colSpan={5} message="No active items are below their reorder level." />}
        </tbody></table></div>
      </SectionCard>
      <SectionCard title="Overdue deliveries">
        <div className="table-responsive"><table className="data-table"><thead><tr><SortableTableHeader label="Purchase order" sortKey="orderNumber" activeSortKey={overdueSorting.sortKey} direction={overdueSorting.direction} onSort={overdueSorting.sortBy} /><SortableTableHeader label="Expected" sortKey="expectedOn" activeSortKey={overdueSorting.sortKey} direction={overdueSorting.direction} onSort={overdueSorting.sortBy} /><SortableTableHeader label="Supplier" sortKey="supplier" activeSortKey={overdueSorting.sortKey} direction={overdueSorting.direction} onSort={overdueSorting.sortBy} /><th>Days overdue</th><SortableTableHeader label="Status" sortKey="status" activeSortKey={overdueSorting.sortKey} direction={overdueSorting.direction} onSort={overdueSorting.sortBy} /></tr></thead><tbody>
          {overdueSorting.sorted.slice(0, 6).map((row) => {
            const expectedDate = new Date(`${row.expectedOn}T00:00:00Z`)
            const todayDate = new Date(`${today}T00:00:00Z`)
            const daysOverdue = Math.max(1, Math.floor((todayDate.getTime() - expectedDate.getTime()) / 86400000))
            return <tr key={row.id}><td className="reference-code"><span className="copyable-id"><span>{row.orderNumber}</span><button type="button" className="copyable-id-btn" title={`Copy ${row.orderNumber}`} aria-label={`Copy ${row.orderNumber}`} onClick={() => void copyToClipboard(row.orderNumber, row.orderNumber)}><Copy size={12} /></button></span></td><td>{row.expectedOn}</td>
              <td>{suppliers.find((supplier) => supplier.id === row.supplierId)?.name ?? 'Supplier'}</td>
              <td>{daysOverdue}</td><td><StatusBadge status={row.status} /></td></tr>
          })}
          {!overdueOrders.length && <TableEmptyRow colSpan={5} message="No open purchase orders are past their expected receipt date." />}
        </tbody></table></div>
      </SectionCard>
    </div>
    <div className="toolbar-actions">
      <Button type="button" variant="outline" onClick={() => onNavigate('/procurement/requisitions')}><ClipboardList size={15} /> Requisitions & orders</Button>
      <Button type="button" variant="outline" onClick={() => onNavigate('/procurement/inventory')}><PackageCheck size={15} /> Inventory & stores</Button>
      <Button type="button" variant="outline" onClick={() => onNavigate('/procurement/assets')}><Building2 size={15} /> Asset register</Button>
      <span className="application-details-empty">{assets.filter((row) => row.status !== 'DISPOSED').length} tracked assets</span>
    </div>
  </>
}

function SuppliersTable({ rows, canManage, onEdit, onStatus }: {
  rows: ApiProcurementSupplier[]; canManage: boolean
  onEdit: (row: ApiProcurementSupplier) => void
  onStatus: (row: ApiProcurementSupplier, status: ApiProcurementSupplier['status']) => void
}) {
  const sorting = useSortedRows(rows, 'name', (row, key) => ({
    name: row.name, contact: row.contactName, expiry: row.complianceExpiresOn, status: row.status,
  } as Record<string, string | number | null | undefined>)[key])
  return <SectionCard title="Supplier directory">
    <div className="table-responsive"><table className="data-table"><thead><tr><SortableTableHeader label="Supplier" sortKey="name" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} /><SortableTableHeader label="Contact" sortKey="contact" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} /><SortableTableHeader label="Compliance expiry" sortKey="expiry" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} /><SortableTableHeader label="Status" sortKey="status" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} />{canManage && <th>Actions</th>}</tr></thead><tbody>
      {sorting.sorted.map((row) => <tr key={row.id}><td><strong>{row.name}</strong><small>{row.registrationNumber || 'No registration number'}{row.taxNumber ? ` · Tax ${row.taxNumber}` : ''}</small></td>
        <td>{row.contactName}<small>{row.email} · {row.phone}</small></td>
        <td>{row.complianceExpiresOn || 'Not recorded'}</td><td><StatusBadge status={row.status} /></td>
        {canManage && <td><TableRowActions actions={[
          { label: 'Edit supplier', icon: Pencil, onClick: () => onEdit(row) },
          ...(row.status !== 'ACTIVE' ? [{ label: 'Activate supplier', icon: Power, tone: 'success' as const, confirmMessage: `Activate supplier ${row.name}?`, onClick: () => onStatus(row, 'ACTIVE') }] : []),
          ...(row.status === 'ACTIVE' ? [{ label: 'Suspend supplier', icon: ShieldCheck, tone: 'warning' as const, confirmMessage: `Suspend supplier ${row.name}?`, onClick: () => onStatus(row, 'SUSPENDED') }] : []),
        ]} /></td>}</tr>)}
      {!rows.length && <TableEmptyRow colSpan={canManage ? 5 : 4} message="No suppliers have been registered." />}
    </tbody></table></div>
  </SectionCard>
}

function RequisitionSection({ rows, orders, suppliers, departments, canManage, canApprove, canReceive, onEdit, onSubmit, onDecision, onOrder, onCompare, onReceive }: {
  rows: ApiProcurementRequisition[]; orders: ApiProcurementPurchaseOrder[]; suppliers: ApiProcurementSupplier[]
  departments: ApiProcurementDepartmentOption[]
  canManage: boolean; canApprove: boolean; canReceive: boolean
  onEdit: (row: ApiProcurementRequisition) => void; onSubmit: (row: ApiProcurementRequisition) => void
  onDecision: (row: ApiProcurementRequisition) => void; onOrder: (row: ApiProcurementRequisition) => void
  onCompare: (row: ApiProcurementRequisition) => void
  onReceive: (row: ApiProcurementPurchaseOrder) => void
}) {
  const orderByRequisition = new Map(orders.map((order) => [order.requisitionId, order]))
  const requisitionSorting = useSortedRows(rows, 'requisitionNumber', (row, key) => ({
    requisitionNumber: row.requisitionNumber, department: departments.find((unit) => unit.id === row.departmentId)?.name,
    neededBy: row.neededBy, items: row.lines.length, status: row.status,
  } as Record<string, string | number | null | undefined>)[key])
  const orderSorting = useSortedRows(orders, 'orderNumber', (row, key) => ({
    orderNumber: row.orderNumber, supplier: suppliers.find((supplier) => supplier.id === row.supplierId)?.name,
    currency: row.currency, expectedOn: row.expectedOn, status: row.status,
  } as Record<string, string | number | null | undefined>)[key])
  const hasActiveSupplier = suppliers.some((row) => row.status === 'ACTIVE'
    && (!row.complianceExpiresOn || row.complianceExpiresOn >= dateToday()))
  return <div className="procurement-requisition-workspace module-workspace">
    <SectionCard title="Requisition register">
      <div className="table-responsive"><table className="data-table"><thead><tr><SortableTableHeader label="Requisition" sortKey="requisitionNumber" activeSortKey={requisitionSorting.sortKey} direction={requisitionSorting.direction} onSort={requisitionSorting.sortBy} /><SortableTableHeader label="Department" sortKey="department" activeSortKey={requisitionSorting.sortKey} direction={requisitionSorting.direction} onSort={requisitionSorting.sortBy} /><SortableTableHeader label="Need by" sortKey="neededBy" activeSortKey={requisitionSorting.sortKey} direction={requisitionSorting.direction} onSort={requisitionSorting.sortBy} /><SortableTableHeader label="Items" sortKey="items" activeSortKey={requisitionSorting.sortKey} direction={requisitionSorting.direction} onSort={requisitionSorting.sortBy} /><SortableTableHeader label="Status" sortKey="status" activeSortKey={requisitionSorting.sortKey} direction={requisitionSorting.direction} onSort={requisitionSorting.sortBy} /><th>Decision</th><th>Actions</th></tr></thead><tbody>
        {requisitionSorting.sorted.map((row) => {
          const order = orderByRequisition.get(row.id)
          return <tr key={row.id}><td><strong className="reference-code">{row.requisitionNumber}</strong><small>{row.purpose}</small></td>
            <td>{departments.find((unit) => unit.id === row.departmentId)?.name ?? 'Department'}</td><td>{row.neededBy}</td><td>{row.lines.length} · {row.lines.map((line) => `${line.itemDescription} (${line.quantity} ${line.unitOfMeasure})`).join('; ')}</td>
            <td><StatusBadge status={row.status} /></td><td>{row.decisionNote || '—'}</td>
            <td><div className="table-action-cell"><TableRowActions actions={[
              { label: 'Compare quotations', icon: ClipboardCheck, onClick: () => onCompare(row) },
              ...(canManage && row.status === 'DRAFT' ? [
                { label: 'Edit requisition', icon: Pencil, onClick: () => onEdit(row) },
                { label: 'Submit requisition', icon: Send, onClick: () => onSubmit(row) },
              ] : []),
              ...(canApprove && row.status === 'SUBMITTED' ? [{ label: 'Review requisition', icon: ClipboardCheck, onClick: () => onDecision(row) }] : []),
              ...(canManage && row.status === 'APPROVED' && hasActiveSupplier ? [{ label: 'Create purchase order', icon: PackageCheck, tone: 'info' as const, onClick: () => onOrder(row) }] : []),
            ]} />{order && <span className="reference-code">{order.orderNumber}</span>}</div></td>
          </tr>
        })}
        {!rows.length && <TableEmptyRow colSpan={7} message="No procurement requisitions have been created." />}
      </tbody></table></div>
    </SectionCard>
    <SectionCard title="Purchase orders and receiving">
      <div className="table-responsive"><table className="data-table"><thead><tr><SortableTableHeader label="Order" sortKey="orderNumber" activeSortKey={orderSorting.sortKey} direction={orderSorting.direction} onSort={orderSorting.sortBy} /><SortableTableHeader label="Supplier" sortKey="supplier" activeSortKey={orderSorting.sortKey} direction={orderSorting.direction} onSort={orderSorting.sortBy} /><SortableTableHeader label="Currency" sortKey="currency" activeSortKey={orderSorting.sortKey} direction={orderSorting.direction} onSort={orderSorting.sortBy} /><SortableTableHeader label="Expected" sortKey="expectedOn" activeSortKey={orderSorting.sortKey} direction={orderSorting.direction} onSort={orderSorting.sortBy} /><th>Lines received</th><SortableTableHeader label="Status" sortKey="status" activeSortKey={orderSorting.sortKey} direction={orderSorting.direction} onSort={orderSorting.sortBy} />{canReceive && <th />}</tr></thead><tbody>
        {orderSorting.sorted.map((row) => <tr key={row.id}>        <td><strong className="reference-code">{row.orderNumber}</strong><small>From {rows.find((request) => request.id === row.requisitionId)?.requisitionNumber ?? 'Requisition'}</small></td>
          <td>{suppliers.find((supplier) => supplier.id === row.supplierId)?.name ?? 'Supplier record'}</td><td>{row.currency}</td><td>{row.expectedOn ?? 'Not scheduled'}</td>
          <td>{row.lines.filter((line) => line.receivedQuantity >= line.quantity).length} / {row.lines.length}</td><td><StatusBadge status={row.status} /></td>
          {canReceive && <td>{['ORDERED', 'PARTIALLY_RECEIVED'].includes(row.status)
            && <TableRowActions actions={[{ label: 'Record order receipt', icon: PackageCheck, tone: 'success', onClick: () => onReceive(row) }]} />}</td>}</tr>)}
        {!orders.length && <TableEmptyRow colSpan={canReceive ? 7 : 6} message="No purchase orders have been issued." />}
      </tbody></table></div>
    </SectionCard>
  </div>
}

function InventoryTable({ rows, campuses, canManage, canMoveStock, onEdit, onStatus, onMovement, onHistory }: {
  rows: ApiProcurementInventoryItem[]; campuses: ApiProcurementCampusOption[]
  canManage: boolean; canMoveStock: boolean
  onEdit: (row: ApiProcurementInventoryItem) => void; onStatus: (row: ApiProcurementInventoryItem) => void
  onMovement: (row: ApiProcurementInventoryItem) => void
  onHistory: (row: ApiProcurementInventoryItem) => void
}) {
  const sorting = useSortedRows(rows, 'name', (row, key) => ({
    name: row.name, category: row.category, campus: campuses.find((campus) => campus.id === row.campusId)?.name,
    quantity: row.quantityOnHand, reorderLevel: row.reorderLevel, status: row.active ? 'Active' : 'Inactive',
  } as Record<string, string | number | null | undefined>)[key])
  return <SectionCard title="Inventory catalogue and stock levels">
    <div className="table-responsive"><table className="data-table"><thead><tr><SortableTableHeader label="Stock item" sortKey="name" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} /><SortableTableHeader label="Category" sortKey="category" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} /><SortableTableHeader label="Campus" sortKey="campus" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} /><SortableTableHeader label="On hand" sortKey="quantity" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} /><SortableTableHeader label="Reorder level" sortKey="reorderLevel" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} /><SortableTableHeader label="Status" sortKey="status" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} /><th>Actions</th></tr></thead><tbody>
      {sorting.sorted.map((row) => <tr key={row.id}><td><strong>{row.name}</strong><small>{row.itemCode}</small></td>
        <td>{row.category}</td><td>{campuses.find((campus) => campus.id === row.campusId)?.name ?? 'Campus'}</td><td>{row.quantityOnHand} {row.unitOfMeasure}</td>
        <td>{row.reorderLevel} {row.unitOfMeasure}</td><td>{row.lowStock ? <Badge tone="warning">Reorder</Badge> : <StatusBadge status={row.active ? 'ACTIVE' : 'INACTIVE'} />}</td>
        <td><TableRowActions actions={[
          { label: 'View stock history', icon: History, onClick: () => onHistory(row) },
          ...(canManage ? [
            { label: 'Edit inventory item', icon: Pencil, onClick: () => onEdit(row) },
            { label: row.active ? 'Deactivate inventory item' : 'Activate inventory item', icon: Power, tone: row.active ? 'warning' as const : 'success' as const, confirmMessage: `Are you sure you want to ${row.active ? 'deactivate' : 'activate'} ${row.name}?`, onClick: () => onStatus(row) },
          ] : []),
          ...(canMoveStock && row.active ? [{ label: 'Issue or adjust stock', icon: Boxes, onClick: () => onMovement(row) }] : []),
        ]} /></td></tr>)}
      {!rows.length && <TableEmptyRow colSpan={7} message="No inventory items have been configured." />}
    </tbody></table></div>
  </SectionCard>
}

function AssetsTable({ rows, campuses, departments, staff, assignments, canManage, onEdit, onAssign, onReturn, onStatus }: {
  rows: ApiProcurementAsset[]; campuses: ApiProcurementCampusOption[]; departments: ApiProcurementDepartmentOption[]
  staff: ApiProcurementStaffOption[]; assignments: ApiAssetAssignment[]; canManage: boolean; onEdit: (row: ApiProcurementAsset) => void
  onAssign: (row: ApiProcurementAsset) => void; onReturn: (assignment: ApiAssetAssignment) => void
  onStatus: (row: ApiProcurementAsset, status: ApiProcurementAssetStatus) => void
}) {
  const assetById = new Map(rows.map((row) => [row.id, row]))
  const custodianName = (id: string | null) => staff.find((person) => person.accountId === id)?.name ?? (id ? `Custodian ${maskDatabaseId(id)}` : 'Unassigned')
  const assetSorting = useSortedRows(rows, 'assetTag', (row, key) => ({
    assetTag: row.assetTag, name: row.name, department: departments.find((unit) => unit.id === row.departmentId)?.name,
    campus: campuses.find((campus) => campus.id === row.campusId)?.name, acquiredOn: row.acquiredOn,
    value: row.acquisitionCost, status: row.status,
  } as Record<string, string | number | null | undefined>)[key])
  const assignmentSorting = useSortedRows(assignments, 'asset', (row, key) => ({
    asset: assetById.get(row.assetId)?.assetTag ?? row.assetId, custodian: custodianName(row.custodianId),
    department: row.departmentId ? departments.find((unit) => unit.id === row.departmentId)?.name : '',
    assigned: row.assignedAt, returned: row.returnedAt, status: row.status,
  } as Record<string, string | number | null | undefined>)[key])
  return <div className="module-workspace">
  <SectionCard title="Institutional asset register">
    <div className="table-responsive"><table className="data-table"><thead><tr><SortableTableHeader label="Asset" sortKey="assetTag" activeSortKey={assetSorting.sortKey} direction={assetSorting.direction} onSort={assetSorting.sortBy} /><SortableTableHeader label="Department / assignee" sortKey="department" activeSortKey={assetSorting.sortKey} direction={assetSorting.direction} onSort={assetSorting.sortBy} /><SortableTableHeader label="Campus" sortKey="campus" activeSortKey={assetSorting.sortKey} direction={assetSorting.direction} onSort={assetSorting.sortBy} /><SortableTableHeader label="Acquired" sortKey="acquiredOn" activeSortKey={assetSorting.sortKey} direction={assetSorting.direction} onSort={assetSorting.sortBy} /><SortableTableHeader label="Value" sortKey="value" activeSortKey={assetSorting.sortKey} direction={assetSorting.direction} onSort={assetSorting.sortBy} /><SortableTableHeader label="Lifecycle" sortKey="status" activeSortKey={assetSorting.sortKey} direction={assetSorting.direction} onSort={assetSorting.sortBy} />{canManage && <th>Actions</th>}</tr></thead><tbody>
      {assetSorting.sorted.map((row) => <tr key={row.id}><td><strong className="reference-code">{row.assetTag}</strong><small>{row.name} · {row.category}{row.serialNumber ? ` · ${row.serialNumber}` : ''}</small></td>
        <td>{departments.find((unit) => unit.id === row.departmentId)?.name ?? 'Department'}<small>{staff.find((person) => person.accountId === row.assignedTo)?.name ?? 'Unassigned'}</small></td>
        <td>{campuses.find((campus) => campus.id === row.campusId)?.name ?? 'Campus'}</td><td>{row.acquiredOn}</td>
        <td>{row.currency} {row.acquisitionCost.toLocaleString()}</td><td><StatusBadge status={row.status} /></td>
        {canManage && <td><TableRowActions actions={[
          ...(row.status !== 'DISPOSED' ? [
            { label: 'Edit asset', icon: Pencil, onClick: () => onEdit(row) },
            { label: 'Assign custodian', icon: ClipboardCheck, onClick: () => onAssign(row) },
          ] : []),
          ...(row.status === 'IN_SERVICE' ? [{ label: 'Send asset to repair', icon: Wrench, tone: 'warning' as const, confirmMessage: `Send asset ${row.assetTag} for repair?`, onClick: () => onStatus(row, 'UNDER_REPAIR') }] : []),
          ...(row.status === 'UNDER_REPAIR' ? [{ label: 'Return asset to service', icon: PackageCheck, tone: 'success' as const, confirmMessage: `Return asset ${row.assetTag} to service?`, onClick: () => onStatus(row, 'IN_SERVICE') }] : []),
          ...(row.status !== 'DISPOSED' ? [{ label: 'Dispose asset', icon: Archive, tone: 'danger' as const, confirmMessage: `Dispose asset ${row.assetTag}? Disposal is a permanent lifecycle status.`, onClick: () => onStatus(row, 'DISPOSED') }] : []),
        ]} /></td>}</tr>)}
      {!rows.length && <TableEmptyRow colSpan={canManage ? 7 : 6} message="No institutional assets have been registered." />}
    </tbody></table></div>
  </SectionCard>
  <SectionCard title="Custody assignments">
    <div className="table-responsive"><table className="data-table"><thead><tr><SortableTableHeader label="Asset" sortKey="asset" activeSortKey={assignmentSorting.sortKey} direction={assignmentSorting.direction} onSort={assignmentSorting.sortBy} /><SortableTableHeader label="Custodian" sortKey="custodian" activeSortKey={assignmentSorting.sortKey} direction={assignmentSorting.direction} onSort={assignmentSorting.sortBy} /><SortableTableHeader label="Department" sortKey="department" activeSortKey={assignmentSorting.sortKey} direction={assignmentSorting.direction} onSort={assignmentSorting.sortBy} /><SortableTableHeader label="Assigned" sortKey="assigned" activeSortKey={assignmentSorting.sortKey} direction={assignmentSorting.direction} onSort={assignmentSorting.sortBy} /><SortableTableHeader label="Returned" sortKey="returned" activeSortKey={assignmentSorting.sortKey} direction={assignmentSorting.direction} onSort={assignmentSorting.sortBy} /><SortableTableHeader label="Status" sortKey="status" activeSortKey={assignmentSorting.sortKey} direction={assignmentSorting.direction} onSort={assignmentSorting.sortBy} />{canManage && <th>Actions</th>}</tr></thead><tbody>
      {assignmentSorting.sorted.map((row) => <tr key={row.id}><td><strong className="reference-code">{assetById.get(row.assetId)?.assetTag ?? maskDatabaseId(row.assetId)}</strong><small>{assetById.get(row.assetId)?.name ?? 'Asset'}</small></td>
        <td>{custodianName(row.custodianId)}</td>
        <td>{row.departmentId ? departments.find((unit) => unit.id === row.departmentId)?.name ?? 'Department' : '—'}</td>
        <td>{row.assignedAt ? new Date(row.assignedAt).toLocaleDateString() : '—'}</td>
        <td>{row.returnedAt ? new Date(row.returnedAt).toLocaleDateString() : 'Still with custodian'}</td>
        <td><StatusBadge status={row.status} /></td>
        {canManage && <td>{row.status === 'ASSIGNED' && <TableRowActions actions={[{ label: 'Record return', icon: PackageCheck, tone: 'success' as const, confirmMessage: 'Record this asset as returned by the custodian?', onClick: () => onReturn(row) }]} />}</td>}</tr>)}
      {!assignments.length && <TableEmptyRow colSpan={canManage ? 7 : 6} message="No custody assignments have been recorded. Use Assign custodian on an asset." />}
    </tbody></table></div>
  </SectionCard>
  </div>
}

function DialogView({ dialog, close, perform, departments, campuses, staff, currency, inventory, suppliers, movements }: {
  dialog: Dialog; close: () => void; perform: (action: () => Promise<unknown>, success: string) => Promise<void>
  departments: ApiProcurementDepartmentOption[]; campuses: ApiProcurementCampusOption[]
  staff: ApiProcurementStaffOption[]; currency: string; inventory: ApiProcurementInventoryItem[]
  suppliers: ApiProcurementSupplier[]; movements: ApiProcurementStockMovement[]
}) {
  if (dialog.kind === 'supplier') return <SupplierForm row={dialog.row} close={close} perform={perform} />
  if (dialog.kind === 'requisition') return <RequisitionForm row={dialog.row} departments={departments}
    inventory={inventory.filter((row) => row.active)} close={close} perform={perform} />
  if (dialog.kind === 'decision') return <DecisionForm row={dialog.row} close={close} perform={perform} />
  if (dialog.kind === 'purchase-order') return <PurchaseOrderForm row={dialog.row} suppliers={suppliers}
    currency={currency} close={close} perform={perform} />
  if (dialog.kind === 'receipt') return <ReceiptForm row={dialog.row} close={close} perform={perform} />
  if (dialog.kind === 'inventory') return <InventoryForm row={dialog.row} campuses={campuses} close={close} perform={perform} />
  if (dialog.kind === 'movement') return <MovementForm row={dialog.row} departments={departments} staff={staff} close={close} perform={perform} />
  if (dialog.kind === 'movements') return <MovementHistory row={dialog.row} rows={movements}
    departments={departments} staff={staff} close={close} />
  if (dialog.kind === 'asset-assign') return <AssetAssignForm row={dialog.row} departments={departments}
    staff={staff} close={close} perform={perform} />
  if (dialog.kind === 'quotation-compare') return <QuotationComparison row={dialog.row} close={close} />
  return <AssetForm row={dialog.row} departments={departments} campuses={campuses} staff={staff}
    inventory={inventory.filter((item) => item.active || item.id === dialog.row?.inventoryItemId)}
    currency={currency} close={close} perform={perform} />
}

function AssetAssignForm({ row, departments, staff, close, perform }: {
  row: ApiProcurementAsset; departments: ApiProcurementDepartmentOption[]
  staff: ApiProcurementStaffOption[]; close: () => void
  perform: (action: () => Promise<unknown>, success: string) => Promise<void>
}) {
  const id = 'procurement-asset-assign-form'
  const submit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    void perform(() => admissionsApi.assignProcurementAsset(row.id, {
      custodianId: selectField(form, 'custodianId') ?? undefined,
      departmentId: optional(selectField(form, 'departmentId')) ?? undefined,
    }), `Asset ${row.assetTag} assigned to custodian.`)
  }
  return <ModalShell title="Assign asset custodian"
    description={`Assign ${row.assetTag} — ${row.name} to a staff custodian. The asset must be returned before it can be reassigned.`}
    icon={<Archive size={20} />} onClose={close}
    footer={<><Button type="button" variant="ghost" onClick={close}>Cancel</Button>
      <Button type="submit" form={id}>Assign asset</Button></>}>
    <form id={id} onSubmit={submit}><div className="live-form-grid">
      <label className="live-field"><span>Custodian (staff)</span><select name="custodianId" required defaultValue="">
        <option value="" disabled>Select custodian</option>
        {staff.map((person) => <option key={person.accountId} value={person.accountId}>{person.name}</option>)}
      </select></label>
      <label className="live-field"><span>Department (optional)</span><select name="departmentId" defaultValue={row.departmentId ?? ''}>
        <option value="">Asset department</option>
        {departments.map((unit) => <option key={unit.id} value={unit.id}>{unit.name}</option>)}
      </select></label>
    </div></form>
  </ModalShell>
}

function QuotationComparison({ row, close }: {
  row: ApiProcurementRequisition; close: () => void
}) {
  const [comparison, setComparison] = useState<Awaited<ReturnType<typeof admissionsApi.procurementQuotationComparison>> | null>(null)
  const [error, setError] = useState('')
  useEffect(() => {
    let active = true
    void admissionsApi.procurementQuotationComparison(row.id)
      .then((data) => { if (active) setComparison(data) })
      .catch((caught) => { if (active) setError(errorText(caught, 'Quotation comparison could not be loaded.')) })
    return () => { active = false }
  }, [row.id])
  return <ModalShell title="Quotation comparison"
    description={`Side-by-side quotations for requisition ${row.requisitionNumber}, ranked by amount.`}
    icon={<ClipboardCheck size={20} />} onClose={close}
    footer={<Button type="button" variant="ghost" onClick={close}>Close</Button>}>
    {error ? <ErrorState title="Comparison unavailable" description={error} /> :
      !comparison ? <ContentSkeleton label="Loading quotation comparison" /> :
      comparison.rows.length === 0 ? <p>No supplier quotations have been submitted for this requisition yet.</p> : <>
        <p className="live-form-hint">Lowest: {comparison.lowestAmount?.toLocaleString()} {comparison.currency ?? ''}
          {comparison.potentialSavings != null ? ` · potential saving vs highest: ${comparison.potentialSavings.toLocaleString()} ${comparison.currency ?? ''}` : ''}</p>
        <div className="table-responsive"><table className="data-table">
          <thead><tr><th>Rank</th><th>Supplier</th><th>Reference</th><th>Amount</th><th>Valid until</th><th>Status</th><th>Premium over lowest</th></tr></thead>
          <tbody>{comparison.rows.map((quote) => <tr key={quote.quotationId}>
            <td>{quote.rank}{quote.lowest ? ' · Lowest' : ''}</td>
            <td>{maskDatabaseId(quote.supplierId)}</td><td>{quote.quotationReference}</td>
            <td>{quote.amount.toLocaleString()} {quote.currency}</td>
            <td>{quote.validityDate ?? '—'}</td>
            <td><StatusBadge status={quote.status} /></td>
            <td>{quote.premiumOverLowest == null ? '—' : `+${quote.premiumOverLowest.toLocaleString()}`}</td>
          </tr>)}</tbody>
        </table></div></>}
  </ModalShell>
}

function SupplierForm({ row, close, perform }: {
  row?: ApiProcurementSupplier; close: () => void
  perform: (action: () => Promise<unknown>, success: string) => Promise<void>
}) {
  const id = 'procurement-supplier-form'
  const submit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    const payload = {
      name: selectField(form, 'name'), registrationNumber: optional(selectField(form, 'registrationNumber')),
      taxNumber: optional(selectField(form, 'taxNumber')), contactName: selectField(form, 'contactName'),
      email: selectField(form, 'email'), phone: selectField(form, 'phone'), address: selectField(form, 'address'),
      complianceExpiresOn: optional(selectField(form, 'complianceExpiresOn')), notes: selectField(form, 'notes'),
    }
    void perform(() => row ? admissionsApi.updateProcurementSupplier(row.id, payload)
      : admissionsApi.createProcurementSupplier(payload), row ? 'Supplier updated.' : 'Supplier registered for review.')
  }
  return <ModalShell title={row ? 'Update supplier' : 'Register supplier'}
    description="Record vendor identity, contacts, and compliance expiry before supplier approval."
    onClose={close} footer={<><Button type="button" variant="outline" onClick={close}>Cancel</Button>
      <Button type="submit" form={id}>{row ? 'Save supplier' : 'Register supplier'}</Button></>}>
    <form id={id} className="modal-form-grid" onSubmit={submit}>
      <label>Supplier name<input name="name" required maxLength={180} defaultValue={row?.name ?? ''} /></label>
      <label>Contact person<input name="contactName" required maxLength={120} defaultValue={row?.contactName ?? ''} /></label>
      <label>Registration number<input name="registrationNumber" maxLength={80} defaultValue={row?.registrationNumber ?? ''} /></label>
      <label>Tax number<input name="taxNumber" maxLength={80} defaultValue={row?.taxNumber ?? ''} /></label>
      <label>Email<input name="email" type="email" required maxLength={180} defaultValue={row?.email ?? ''} /></label>
      <label>Phone<PhoneNumberInput name="phone" required defaultValue={row?.phone ?? ''} /></label>
      <label className="modal-form-wide">Business address<input name="address" required maxLength={300} defaultValue={row?.address ?? ''} /></label>
      <label>Compliance expires<input name="complianceExpiresOn" type="date" defaultValue={row?.complianceExpiresOn ?? ''} /></label>
      <label className="modal-form-wide">Notes<textarea name="notes" maxLength={1200} defaultValue={row?.notes ?? ''} /></label>
    </form>
  </ModalShell>
}

function RequisitionForm({ row, departments, inventory, close, perform }: {
  row?: ApiProcurementRequisition; departments: ApiProcurementDepartmentOption[]
  inventory: ApiProcurementInventoryItem[]; close: () => void
  perform: (action: () => Promise<unknown>, success: string) => Promise<void>
}) {
  const id = 'procurement-requisition-form'
  const [lines, setLines] = useState<LineDraft[]>(() => row?.lines.map((line) => ({
    inventoryItemId: line.inventoryItemId ?? '', itemDescription: line.itemDescription,
    quantity: String(line.quantity), unitOfMeasure: line.unitOfMeasure, estimatedUnitCost: String(line.estimatedUnitCost),
  })) ?? [emptyLine()])
  const updateLine = (index: number, patch: Partial<LineDraft>) =>
    setLines((current) => current.map((line, lineIndex) => lineIndex === index ? { ...line, ...patch } : line))
  const submit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    const payload = {
      departmentId: selectField(form, 'departmentId'), purpose: selectField(form, 'purpose'),
      neededBy: selectField(form, 'neededBy'),
      lines: lines.map((line) => ({
        inventoryItemId: line.inventoryItemId || null, itemDescription: line.itemDescription,
        quantity: Number(line.quantity), unitOfMeasure: line.unitOfMeasure, estimatedUnitCost: Number(line.estimatedUnitCost),
      })),
    }
    void perform(() => row ? admissionsApi.updateProcurementRequisition(row.id, payload)
      : admissionsApi.createProcurementRequisition(payload), row ? 'Draft requisition updated.' : 'Requisition saved as a draft.')
  }
  return <ModalShell title={row ? 'Edit requisition draft' : 'New requisition'}
    description="Select the owning department, provide a business purpose, and itemize the request."
    onClose={close} className="procurement-modal-wide" footer={<><Button type="button" variant="outline" onClick={close}>Cancel</Button>
      <Button type="submit" form={id}>{row ? 'Save draft' : 'Save draft'}</Button></>}>
    <form id={id} className="modal-form-grid" onSubmit={submit}>
      <label>Department<select name="departmentId" required defaultValue={row?.departmentId ?? ''}><option value="" disabled>Select a department</option>
        {departments.map((unit) => <option key={unit.id} value={unit.id}>{unit.code} · {unit.name}</option>)}</select></label>
      <label>Required by<input name="neededBy" type="date" min={dateToday()} required defaultValue={row?.neededBy ?? dateToday()} /></label>
      <label className="modal-form-wide">Business purpose<textarea name="purpose" maxLength={1000} required defaultValue={row?.purpose ?? ''} /></label>
      <div className="modal-form-wide"><div className="table-card-head"><strong>Requested lines</strong>
        <Button type="button" variant="outline" size="sm" onClick={() => setLines((current) => [...current, emptyLine()])}><Plus size={14} /> Add line</Button></div>
        {lines.map((line, index) => <div className="procurement-line-editor" key={index}>
          <label>Catalogue item<select value={line.inventoryItemId} onChange={(event) => {
            const selected = inventory.find((item) => item.id === event.target.value)
            updateLine(index, { inventoryItemId: selected?.id ?? '', itemDescription: selected?.name ?? line.itemDescription,
              unitOfMeasure: selected?.unitOfMeasure ?? line.unitOfMeasure })
          }}><option value="">Custom / non-stock item</option>{inventory.map((item) =>
            <option key={item.id} value={item.id}>{item.itemCode} · {item.name}</option>)}</select></label>
          <label>Description<input value={line.itemDescription} required maxLength={240}
            onChange={(event) => updateLine(index, { itemDescription: event.target.value })} /></label>
          <label>Quantity<input type="number" min="0.0001" step="0.0001" required value={line.quantity}
            onChange={(event) => updateLine(index, { quantity: event.target.value })} /></label>
          <label>Unit<input value={line.unitOfMeasure} required maxLength={32}
            onChange={(event) => updateLine(index, { unitOfMeasure: event.target.value })} /></label>
          <label>Estimated unit cost<input type="number" min="0" step="0.01" required value={line.estimatedUnitCost}
            onChange={(event) => updateLine(index, { estimatedUnitCost: event.target.value })} /></label>
          {lines.length > 1 && <Button type="button" variant="ghost" size="sm" onClick={() => setLines((current) => current.filter((_, lineIndex) => lineIndex !== index))}>Remove</Button>}
        </div>)}
      </div>
    </form>
  </ModalShell>
}

function DecisionForm({ row, close, perform }: {
  row: ApiProcurementRequisition; close: () => void
  perform: (action: () => Promise<unknown>, success: string) => Promise<void>
}) {
  const id = 'procurement-decision-form'
  const [approved, setApproved] = useState(true)
  const submit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    void perform(() => admissionsApi.decideProcurementRequisition(row.id, approved, selectField(form, 'note')),
      approved ? 'Requisition approved.' : 'Requisition rejected.')
  }
  return <ModalShell title="Review requisition" description={`${row.requisitionNumber} · ${row.purpose}`}
    onClose={close} footer={<><Button type="button" variant="outline" onClick={close}>Cancel</Button><Button type="submit" form={id}>{approved ? 'Approve request' : 'Reject request'}</Button></>}>
    <form id={id} className="modal-form-grid" onSubmit={submit}>
      <label className="modal-form-wide">Decision<select value={approved ? 'approve' : 'reject'}
        onChange={(event) => setApproved(event.target.value === 'approve')}><option value="approve">Approve</option><option value="reject">Reject</option></select></label>
      <label className="modal-form-wide">Decision note<textarea name="note" maxLength={1200} placeholder="Record the approval rationale or changes required." /></label>
    </form>
  </ModalShell>
}

function PurchaseOrderForm({ row, suppliers, currency, close, perform }: {
  row: ApiProcurementRequisition; suppliers: ApiProcurementSupplier[]; currency: string; close: () => void
  perform: (action: () => Promise<unknown>, success: string) => Promise<void>
}) {
  const id = 'procurement-order-form'
  const [quotedCosts, setQuotedCosts] = useState<Record<string, string>>(() =>
    Object.fromEntries(row.lines.map((line) => [line.id, String(line.estimatedUnitCost)])))
  const submit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    const expectedOn = selectField(form, 'expectedOn')
    void perform(() => admissionsApi.createProcurementPurchaseOrder(row.id, {
      supplierId: selectField(form, 'supplierId'), expectedOn: optional(expectedOn),
      notes: selectField(form, 'notes'),
      lines: row.lines.map((line) => ({ requisitionLineId: line.id, unitCost: Number(quotedCosts[line.id]) })),
    }), 'Purchase order issued.')
  }
  const quotedTotal = row.lines.reduce((total, line) =>
    total + line.quantity * Number(quotedCosts[line.id] ?? line.estimatedUnitCost), 0)
  return <ModalShell title="Issue purchase order" description={`${row.requisitionNumber} · ${row.lines.length} line(s)`}
    onClose={close} footer={<><Button type="button" variant="outline" onClick={close}>Cancel</Button><Button type="submit" form={id}>Issue purchase order</Button></>}>
    <form id={id} className="modal-form-grid" onSubmit={submit}>
      <label className="modal-form-wide">Approved supplier<select name="supplierId" required defaultValue=""><option value="" disabled>Select an approved supplier</option>
        {suppliers.map((supplier) => <option key={supplier.id} value={supplier.id}>{supplier.name} · {supplier.email}</option>)}</select></label>
      <label>Expected delivery<input name="expectedOn" type="date" min={dateToday()} /></label>
      <div className="modal-form-wide procurement-quote-lines"><strong>Supplier quotation · {currency}</strong>
        {row.lines.map((line) => <label key={line.id}>{line.itemDescription}<small>{line.quantity} {line.unitOfMeasure} · estimate {currency} {line.estimatedUnitCost}</small>
          <input type="number" min="0" step="0.01" required value={quotedCosts[line.id] ?? ''}
            onChange={(event) => setQuotedCosts((current) => ({ ...current, [line.id]: event.target.value }))} /></label>)}
        <p>Purchase order total: <strong>{currency} {quotedTotal.toLocaleString()}</strong></p>
      </div>
      <label className="modal-form-wide">Order notes<textarea name="notes" maxLength={1200} /></label>
    </form>
  </ModalShell>
}

function ReceiptForm({ row, close, perform }: {
  row: ApiProcurementPurchaseOrder; close: () => void
  perform: (action: () => Promise<unknown>, success: string) => Promise<void>
}) {
  const id = 'procurement-receipt-form'
  const [values, setValues] = useState<Record<string, string>>({})
  const openLines = row.lines.filter((line) => line.receivedQuantity < line.quantity)
  const submit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const lines = openLines.filter((line) => Number(values[line.id]) > 0)
      .map((line) => ({ orderLineId: line.id, quantity: Number(values[line.id]) }))
    if (!lines.length) { toast.error('Enter a delivery quantity for at least one line.'); return }
    void perform(() => admissionsApi.receiveProcurementPurchaseOrder(row.id, lines), 'Delivery receipt recorded and stock updated.')
  }
  return <ModalShell title="Record delivery" description={`${row.orderNumber} · ${row.currency}`}
    onClose={close} footer={<><Button type="button" variant="outline" onClick={close}>Cancel</Button><Button type="submit" form={id}>Record receipt</Button></>}>
    <form id={id} className="modal-form-grid" onSubmit={submit}>
      {openLines.map((line) => <label className="modal-form-wide" key={line.id}>{line.itemDescription}
        <small>Ordered {line.quantity} {line.unitOfMeasure}; received {line.receivedQuantity}</small>
        <input type="number" min="0" max={line.quantity - line.receivedQuantity} step="0.0001"
          value={values[line.id] ?? ''} onChange={(event) => setValues((current) => ({ ...current, [line.id]: event.target.value }))} /></label>)}
      {!openLines.length && <p className="modal-form-wide">All order quantities have been received.</p>}
    </form>
  </ModalShell>
}

function InventoryForm({ row, campuses, close, perform }: {
  row?: ApiProcurementInventoryItem; campuses: ApiProcurementCampusOption[]; close: () => void
  perform: (action: () => Promise<unknown>, success: string) => Promise<void>
}) {
  const id = 'procurement-inventory-form'
  const submit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    const payload = { itemCode: selectField(form, 'itemCode'), name: selectField(form, 'name'),
      category: selectField(form, 'category'), unitOfMeasure: selectField(form, 'unitOfMeasure'),
      campusId: selectField(form, 'campusId'), reorderLevel: Number(selectField(form, 'reorderLevel')),
      active: row ? selectField(form, 'active') === 'true' : true }
    void perform(() => row ? admissionsApi.updateProcurementInventoryItem(row.id, payload)
      : admissionsApi.createProcurementInventoryItem(payload), row ? 'Inventory item updated.' : 'Inventory item added.')
  }
  return <ModalShell title={row ? 'Update inventory item' : 'Add inventory item'}
    description="Inventory starts at zero; record an audited adjustment or receive stock against a purchase order."
    onClose={close} footer={<><Button type="button" variant="outline" onClick={close}>Cancel</Button><Button type="submit" form={id}>{row ? 'Save item' : 'Add item'}</Button></>}>
    <form id={id} className="modal-form-grid" onSubmit={submit}>
      <label>Item code<input name="itemCode" required maxLength={48} defaultValue={row?.itemCode ?? ''} /></label>
      <label>Item name<input name="name" required maxLength={180} defaultValue={row?.name ?? ''} /></label>
      <label>Category<input name="category" required maxLength={80} defaultValue={row?.category ?? ''} /></label>
      <label>Unit of measure<input name="unitOfMeasure" required maxLength={32} defaultValue={row?.unitOfMeasure ?? 'each'} /></label>
      <label>Store campus<select name="campusId" required defaultValue={row?.campusId ?? ''}><option value="" disabled>Select campus</option>
        {campuses.map((campus) => <option key={campus.id} value={campus.id}>{campus.code} · {campus.name}</option>)}</select></label>
      <label>Reorder level<input name="reorderLevel" type="number" min="0" step="0.0001" required defaultValue={row?.reorderLevel ?? 0} /></label>
      {row && <label>Status<select name="active" defaultValue={String(row.active)}><option value="true">Active</option><option value="false">Inactive</option></select></label>}
    </form>
  </ModalShell>
}

function MovementForm({ row, departments, staff, close, perform }: {
  row: ApiProcurementInventoryItem; departments: ApiProcurementDepartmentOption[]
  staff: ApiProcurementStaffOption[]; close: () => void
  perform: (action: () => Promise<unknown>, success: string) => Promise<void>
}) {
  const id = 'procurement-stock-movement-form'
  const [type, setType] = useState<'ISSUE'|'ADJUSTMENT'>('ISSUE')
  const submit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    void perform(() => admissionsApi.createProcurementStockMovement(row.id, {
      type, quantity: Number(selectField(form, 'quantity')), reason: selectField(form, 'reason'),
      departmentId: type === 'ISSUE' ? selectField(form, 'departmentId') : null,
      issuedTo: type === 'ISSUE' ? optional(selectField(form, 'issuedTo')) : null,
    }), type === 'ISSUE' ? 'Stock issue recorded.' : 'Stock adjustment recorded.')
  }
  return <ModalShell title="Issue or adjust stock" description={`${row.itemCode} · ${row.name} · ${row.quantityOnHand} ${row.unitOfMeasure} on hand`}
    onClose={close} footer={<><Button type="button" variant="outline" onClick={close}>Cancel</Button><Button type="submit" form={id}>Record movement</Button></>}>
    <form id={id} className="modal-form-grid" onSubmit={submit}>
      <label>Movement type<select value={type} onChange={(event) => setType(event.target.value as 'ISSUE'|'ADJUSTMENT')}>
        <option value="ISSUE">Issue from store</option><option value="ADJUSTMENT">Stock adjustment</option></select></label>
      <label>{type === 'ISSUE' ? 'Quantity to issue' : 'Quantity change (+/-)'}
        <input name="quantity" type="number" step="0.0001" min={type === 'ISSUE' ? '0.0001' : undefined} required /></label>
      {type === 'ISSUE' && <>
        <label>Receiving department<select name="departmentId" required defaultValue=""><option value="" disabled>Select department</option>
          {departments.map((unit) => <option key={unit.id} value={unit.id}>{unit.code} · {unit.name}</option>)}</select></label>
        <label>Issued to staff member<select name="issuedTo" defaultValue=""><option value="">Not assigned to an individual</option>
          {staff.map((person) => <option key={person.accountId} value={person.accountId}>{person.employeeNumber} · {person.name}</option>)}</select></label>
      </>}
      <label className="modal-form-wide">Reason<textarea name="reason" maxLength={500} required placeholder="Record why stock is being issued or corrected." /></label>
    </form>
  </ModalShell>
}

function MovementHistory({ row, rows, departments, staff, close }: {
  row: ApiProcurementInventoryItem; rows: ApiProcurementStockMovement[]
  departments: ApiProcurementDepartmentOption[]; staff: ApiProcurementStaffOption[]; close: () => void
}) {
  return <ModalShell title="Stock movement history" description={`${row.itemCode} · ${row.name}`}
    onClose={close} footer={<Button type="button" variant="outline" onClick={close}>Close</Button>}>
    <div className="table-responsive"><table className="data-table"><thead><tr><th>Recorded</th><th>Type</th><th>Change</th><th>Department / assignee</th><th>Reason</th></tr></thead><tbody>
      {rows.map((movement) => <tr key={movement.id}><td>{new Date(movement.recordedAt).toLocaleString()}</td>
        <td><StatusBadge status={movement.type} /></td><td>{movement.quantityChange} {row.unitOfMeasure}</td>
        <td>{departments.find((unit) => unit.id === movement.departmentId)?.name ?? '—'}
          {movement.issuedTo && <small>{staff.find((person) => person.accountId === movement.issuedTo)?.name ?? 'Staff member'}</small>}</td>
        <td>{movement.reason}</td></tr>)}
      {!rows.length && <TableEmptyRow colSpan={5} message="No stock movements have been recorded." />}
    </tbody></table></div>
  </ModalShell>
}

function AssetForm({ row, departments, campuses, staff, inventory, currency, close, perform }: {
  row?: ApiProcurementAsset; departments: ApiProcurementDepartmentOption[]; campuses: ApiProcurementCampusOption[]
  staff: ApiProcurementStaffOption[]; inventory: ApiProcurementInventoryItem[]; currency: string; close: () => void
  perform: (action: () => Promise<unknown>, success: string) => Promise<void>
}) {
  const id = 'procurement-asset-form'
  const submit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    const payload = {
      assetTag: selectField(form, 'assetTag'), name: selectField(form, 'name'),
      category: selectField(form, 'category'), serialNumber: optional(selectField(form, 'serialNumber')),
      campusId: selectField(form, 'campusId'), departmentId: selectField(form, 'departmentId'),
      assignedTo: optional(selectField(form, 'assignedTo')), inventoryItemId: optional(selectField(form, 'inventoryItemId')),
      acquiredOn: selectField(form, 'acquiredOn'), acquisitionCost: Number(selectField(form, 'acquisitionCost')),
      currency, notes: selectField(form, 'notes'),
    }
    void perform(() => row ? admissionsApi.updateProcurementAsset(row.id, payload)
      : admissionsApi.createProcurementAsset(payload), row ? 'Asset record updated.' : 'Asset registered.')
  }
  return <ModalShell title={row ? 'Update asset record' : 'Register institutional asset'}
    description={`Use existing campus, department, and staff records. Values are recorded in ${currency}.`}
    onClose={close} className="procurement-modal-wide" footer={<><Button type="button" variant="outline" onClick={close}>Cancel</Button><Button type="submit" form={id}>{row ? 'Save asset' : 'Register asset'}</Button></>}>
    <form id={id} className="modal-form-grid" onSubmit={submit}>
      <label>Asset tag<input name="assetTag" required maxLength={48} defaultValue={row?.assetTag ?? ''} /></label>
      <label>Asset name<input name="name" required maxLength={180} defaultValue={row?.name ?? ''} /></label>
      <label>Category<input name="category" required maxLength={80} defaultValue={row?.category ?? ''} /></label>
      <label>Serial number<input name="serialNumber" maxLength={100} defaultValue={row?.serialNumber ?? ''} /></label>
      <label>Campus<select name="campusId" required defaultValue={row?.campusId ?? ''}><option value="" disabled>Select campus</option>
        {campuses.map((campus) => <option key={campus.id} value={campus.id}>{campus.code} · {campus.name}</option>)}</select></label>
      <label>Responsible department<select name="departmentId" required defaultValue={row?.departmentId ?? ''}><option value="" disabled>Select department</option>
        {departments.map((unit) => <option key={unit.id} value={unit.id}>{unit.code} · {unit.name}</option>)}</select></label>
      <label>Assigned staff member<select name="assignedTo" defaultValue={row?.assignedTo ?? ''}><option value="">Unassigned</option>
        {staff.map((person) => <option key={person.accountId} value={person.accountId}>{person.employeeNumber} · {person.name} ({person.jobTitle})</option>)}</select></label>
      <label>Related inventory item<select name="inventoryItemId" defaultValue={row?.inventoryItemId ?? ''}><option value="">No stock link</option>
        {inventory.map((item) => <option key={item.id} value={item.id}>{item.itemCode} · {item.name}</option>)}</select></label>
      <label>Acquisition date<input name="acquiredOn" type="date" max={dateToday()} required defaultValue={row?.acquiredOn ?? dateToday()} /></label>
      <label>Acquisition cost ({currency})<input name="acquisitionCost" type="number" min="0" step="0.01" required defaultValue={row?.acquisitionCost ?? 0} /></label>
      <label className="modal-form-wide">Notes<textarea name="notes" maxLength={1000} defaultValue={row?.notes ?? ''} /></label>
    </form>
  </ModalShell>
}

function ProcurementPlanningAndPaymentsPanel({ departments, currency, canManage, canApprove }: {
  departments: ApiProcurementDepartmentOption[]; currency: string; canManage: boolean; canApprove: boolean
}) {
  const [plans, setPlans] = useState<Awaited<ReturnType<typeof admissionsApi.procurementPlans>>>([])
  const [quotations, setQuotations] = useState<Awaited<ReturnType<typeof admissionsApi.procurementQuotations>>>([])
  const [payments, setPayments] = useState<Awaited<ReturnType<typeof admissionsApi.supplierPayments>>>([])
  const [planModalOpen, setPlanModalOpen] = useState(false)
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    let active = true
    void Promise.all([
      admissionsApi.procurementPlans().catch(() => []),
      admissionsApi.procurementQuotations().catch(() => []),
      admissionsApi.supplierPayments().catch(() => []),
    ]).then(([p, q, pay]) => {
      if (!active) return
      setPlans(p); setQuotations(q); setPayments(pay)
    })
    return () => { active = false }
  }, [reloadKey])

  const refresh = () => setReloadKey((k) => k + 1)
  const planSorting = useSortedRows(plans, 'title', (row, key) => ({
    title: row.title, fiscalYear: row.fiscalYear, budget: row.plannedBudget, status: row.status,
  }[key as 'title' | 'fiscalYear' | 'budget' | 'status']))
  const transactionRows = [
    ...quotations.map((quotation) => ({
      id: `q-${quotation.id}`, type: 'QUOTATION', supplierReference: quotation.supplierName,
      detail: `Valid ${quotation.validityDays} days`, amount: quotation.quotedAmount,
      currency: quotation.currency, status: quotation.status,
      action: canApprove && quotation.status === 'SUBMITTED' && <div className="student-row-actions">
        <Button type="button" size="sm" onClick={() => void admissionsApi.decideProcurementQuotation(quotation.id, true).then(() => { toast.success('Quotation accepted.'); refresh() })}>Accept</Button>
        <Button type="button" size="sm" variant="outline" onClick={() => void admissionsApi.decideProcurementQuotation(quotation.id, false).then(() => { toast.success('Quotation rejected.'); refresh() })}>Reject</Button>
      </div>,
    })),
    ...payments.map((payment) => ({
      id: `sp-${payment.id}`, type: 'SUPPLIER PAYMENT', supplierReference: `PO ${maskDatabaseId(payment.purchaseOrderId)}`,
      detail: payment.paymentReference ?? 'Awaiting payment', amount: payment.amount,
      currency: payment.currency, status: payment.status,
      action: canManage && payment.status !== 'PAID' && <Button type="button" size="sm" onClick={() => {
        void promptInput({
          title: 'Record supplier payment',
          label: 'Bank or payment reference',
          placeholder: 'e.g. EFT-2026-00419',
          confirmText: 'Record payment',
          tone: 'primary',
        }).then((ref) => {
          if (!ref?.trim()) return
          void admissionsApi.paySupplierPayment(payment.id, ref.trim())
            .then(() => { toast.success('Supplier payment recorded.'); refresh() })
            .catch((err) => toast.error(err instanceof Error ? err.message : 'Could not record payment.'))
        })
      }}>Record payment</Button>,
    })),
  ]
  const transactionSorting = useSortedRows(transactionRows, 'supplierReference', (row, key) => ({
    type: row.type, supplierReference: row.supplierReference, amount: row.amount, status: row.status,
  }[key as 'type' | 'supplierReference' | 'amount' | 'status']))

  return <>
    <Card className="module-table-card" style={{ marginTop: 16 }}>
      <div className="table-card-head">
        <div><h4>Procurement plans ({plans.length})</h4><p>Annual departmental procurement budgets and approval status.</p></div>
        {canManage && <Button type="button" size="sm" onClick={() => setPlanModalOpen(true)}><Plus size={14} /> Create plan</Button>}
      </div>
      <div className="table-responsive"><table className="data-table">
        <thead><tr>
          <SortableTableHeader label="Title" sortKey="title" activeSortKey={planSorting.sortKey} direction={planSorting.direction} onSort={planSorting.sortBy} />
          <SortableTableHeader label="Fiscal year" sortKey="fiscalYear" activeSortKey={planSorting.sortKey} direction={planSorting.direction} onSort={planSorting.sortBy} />
          <SortableTableHeader label="Budget" sortKey="budget" activeSortKey={planSorting.sortKey} direction={planSorting.direction} onSort={planSorting.sortBy} />
          <SortableTableHeader label="Status" sortKey="status" activeSortKey={planSorting.sortKey} direction={planSorting.direction} onSort={planSorting.sortBy} />
          <th>Action</th>
        </tr></thead>
        <tbody>{plans.length ? planSorting.sorted.map((p) => <tr key={p.id}>
          <td><strong>{p.title}</strong></td><td>{p.fiscalYear}</td>
          <td>{p.plannedBudget.toLocaleString()} {p.currency}</td>
          <td><Badge tone={p.status === 'APPROVED' ? 'success' : 'warning'}>{p.status}</Badge></td>
          <td>{canApprove && p.status !== 'APPROVED' && <Button type="button" size="sm" onClick={() => void admissionsApi.approveProcurementPlan(p.id).then(() => { toast.success('Plan approved.'); refresh() })}>Approve</Button>}</td>
        </tr>) : <TableEmptyRow colSpan={5} message="No procurement plans created yet." />}</tbody>
      </table></div>
    </Card>

    <Card className="module-table-card" style={{ marginTop: 16 }}>
      <div className="table-card-head"><div><h4>Supplier quotations ({quotations.length}) &amp; payments ({payments.length})</h4><p>Evaluate vendor quotes and settle approved supplier payments.</p></div></div>
      <div className="table-responsive"><table className="data-table">
        <thead><tr>
          <SortableTableHeader label="Type" sortKey="type" activeSortKey={transactionSorting.sortKey} direction={transactionSorting.direction} onSort={transactionSorting.sortBy} />
          <SortableTableHeader label="Supplier / Reference" sortKey="supplierReference" activeSortKey={transactionSorting.sortKey} direction={transactionSorting.direction} onSort={transactionSorting.sortBy} />
          <SortableTableHeader label="Amount" sortKey="amount" activeSortKey={transactionSorting.sortKey} direction={transactionSorting.direction} onSort={transactionSorting.sortBy} />
          <SortableTableHeader label="Status" sortKey="status" activeSortKey={transactionSorting.sortKey} direction={transactionSorting.direction} onSort={transactionSorting.sortBy} />
          <th>Action</th>
        </tr></thead>
        <tbody>
          {transactionSorting.sorted.map((row) => <tr key={row.id}>
            <td><Badge tone={row.type === 'QUOTATION' ? 'info' : 'purple'}>{row.type}</Badge></td>
            <td><strong>{row.supplierReference}</strong><small>{row.detail}</small></td>
            <td>{row.amount.toLocaleString()} {row.currency}</td>
            <td><Badge tone={row.status === 'ACCEPTED' || row.status === 'PAID' ? 'success' : row.status === 'REJECTED' ? 'danger' : 'warning'}>{row.status}</Badge></td>
            <td>{row.action}</td>
          </tr>)}
          {transactionSorting.sorted.length === 0 && <TableEmptyRow colSpan={5} message="No quotations or supplier payments recorded yet." />}
        </tbody>
      </table></div>
    </Card>

    {planModalOpen && <ModalShell title="Create procurement plan" description="Define an annual procurement plan for a department." onClose={() => setPlanModalOpen(false)} footer={<><Button type="button" variant="ghost" onClick={() => setPlanModalOpen(false)}>Cancel</Button><Button type="submit" form="create-procurement-plan-form">Create plan</Button></>}>
      <form id="create-procurement-plan-form" className="modal-form-grid" onSubmit={(e) => {
        e.preventDefault()
        const form = new FormData(e.currentTarget)
        void admissionsApi.createProcurementPlan({
          title: String(form.get('title')).trim(),
          fiscalYear: String(form.get('fiscalYear')).trim(),
          academicUnitId: String(form.get('academicUnitId') || '') || undefined,
          plannedBudget: Number(form.get('plannedBudget')),
          currency: String(form.get('currency')).trim() || currency,
        }).then(() => { toast.success('Procurement plan created.'); setPlanModalOpen(false); refresh() })
          .catch((err) => toast.error(err instanceof Error ? err.message : 'Could not create plan.'))
      }}>
        <label className="modal-form-wide">Plan title<input name="title" required placeholder="e.g. FY2026 Laboratory Equipment Plan" /></label>
        <label>Fiscal year<input name="fiscalYear" required defaultValue="2026/2027" /></label>
        <label>Department<select name="academicUnitId" defaultValue=""><option value="">Institution-wide</option>{departments.map((d) => <option key={d.id} value={d.id}>{d.code} · {d.name}</option>)}</select></label>
        <label>Planned budget<input name="plannedBudget" type="number" step="0.01" min="0" required /></label>
        <label>Currency<input name="currency" defaultValue={currency} maxLength={12} /></label>
      </form>
    </ModalShell>}
  </>
}
