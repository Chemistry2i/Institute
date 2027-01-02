import { useEffect, useState, type FormEvent, type ReactNode } from 'react'
import { Link, useLocation } from 'react-router-dom'
import { BedDouble, Building2, CalendarDays, Check, ClipboardList, Eye, Pencil, Power, RefreshCw, UsersRound, Wrench, X } from 'lucide-react'
import toast from 'react-hot-toast'
import {
  admissionsApi,
  type ApiAcademicPeriod,
  type ApiAccommodationAllocation,
  type ApiAccommodationAllocationHistory,
  type ApiAccommodationInvoiceLink,
  type ApiAccommodationApplication,
  type ApiAccommodationMaintenance,
  type ApiAccommodationOverview,
  type ApiAccommodationPeriod,
  type ApiAccommodationResidence,
  type ApiAccommodationRoom,
  type ApiInvoice,
  type ApiStudent,
} from '../../admissions-api'
import { useAppContext } from '../../app-context'
import { Badge, Button, Card, ContentSkeleton, EmptyNotice, ErrorState, KpiCard, OverviewSkeleton, SortableTableHeader, TableRowActions, sortTableRows, type TableSortDirection } from '../shared/ui'
import { ModalShell } from '../shared/ModuleWorkspace'

type Section = 'overview' | 'residences' | 'applications' | 'allocations' | 'maintenance'
type Dialog =
  | { kind: 'residence'; residence?: ApiAccommodationResidence }
  | { kind: 'room'; room?: ApiAccommodationRoom }
  | { kind: 'bulk-rooms' }
  | { kind: 'application' }
  | { kind: 'allocation'; application: ApiAccommodationApplication }
  | { kind: 'allocation-view'; allocation: ApiAccommodationAllocation }
  | { kind: 'reject'; application: ApiAccommodationApplication }
  | { kind: 'maintenance' }
  | { kind: 'maintenance-status'; request: ApiAccommodationMaintenance }

const sectionLinks: Array<{ key: Section; label: string; href: string; icon: typeof Building2 }> = [
  { key: 'overview', label: 'Overview', href: '/accommodation', icon: Building2 },
  { key: 'residences', label: 'Residences & rooms', href: '/accommodation/residences', icon: BedDouble },
  { key: 'applications', label: 'Applications', href: '/accommodation/applications', icon: ClipboardList },
  { key: 'allocations', label: 'Room allocations', href: '/accommodation/allocations', icon: UsersRound },
  { key: 'maintenance', label: 'Check-in & maintenance', href: '/accommodation/operations', icon: Wrench },
]

function currentSection(path: string): Section {
  if (path.endsWith('/residences')) return 'residences'
  if (path.endsWith('/applications')) return 'applications'
  if (path.endsWith('/allocations')) return 'allocations'
  if (path.endsWith('/operations')) return 'maintenance'
  return 'overview'
}

function errorText(error: unknown, fallback: string) {
  return error instanceof Error ? error.message : fallback
}

function dateLabel(value: string) {
  return new Date(`${value.slice(0, 10)}T00:00:00`).toLocaleDateString()
}

function dateTimeLabel(value: string) {
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? value : date.toLocaleString()
}

function invoicePaymentStatus(invoice: ApiInvoice) {
  if (invoice.status === 'DRAFT') return 'Draft · not posted'
  if (invoice.status === 'VOID') return 'Voided'
  if (invoice.outstanding <= 0) return 'Paid'
  if (invoice.outstanding < invoice.totalAmount) return 'Partially paid'
  return 'Unpaid'
}

export function AccommodationManagement() {
  const { can } = useAppContext()
  const { pathname } = useLocation()
  const section = currentSection(pathname)
  const [overview, setOverview] = useState<ApiAccommodationOverview | null>(null)
  const [residences, setResidences] = useState<ApiAccommodationResidence[]>([])
  const [rooms, setRooms] = useState<ApiAccommodationRoom[]>([])
  const [applications, setApplications] = useState<ApiAccommodationApplication[]>([])
  const [allocations, setAllocations] = useState<ApiAccommodationAllocation[]>([])
  const [maintenance, setMaintenance] = useState<ApiAccommodationMaintenance[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)
  const [dialog, setDialog] = useState<Dialog | null>(null)

  const canWrite = can('accommodation.write')
  const canManage = can('accommodation.manage')
  const canViewFinance = can('finance.view')
  const canLinkInvoice = canViewFinance && can('finance.manage')

  useEffect(() => {
    if (!can('accommodation.view')) return
    let active = true
    setLoading(true)
    setError('')
    void Promise.all([
      admissionsApi.accommodationOverview(),
      admissionsApi.accommodationResidences(),
      admissionsApi.accommodationRooms(),
      admissionsApi.accommodationApplications(),
      admissionsApi.accommodationAllocations(),
      admissionsApi.accommodationMaintenance(),
    ]).then(([overviewRow, residenceRows, roomRows, applicationRows, allocationRows, maintenanceRows]) => {
      if (!active) return
      setOverview(overviewRow)
      setResidences(residenceRows)
      setRooms(roomRows)
      setApplications(applicationRows)
      setAllocations(allocationRows)
      setMaintenance(maintenanceRows)
    }).catch((caught) => {
      if (active) setError(errorText(caught, 'Accommodation records could not be loaded.'))
    }).finally(() => {
      if (active) setLoading(false)
    })
    return () => { active = false }
  }, [can, reloadKey])

  const refresh = () => setReloadKey((key) => key + 1)
  const saveResidence = (row: ApiAccommodationResidence) => {
    setResidences((current) => [row, ...current.filter((item) => item.id !== row.id)])
    setDialog(null)
    refresh()
  }
  const saveRoom = (row: ApiAccommodationRoom) => {
    setRooms((current) => [row, ...current.filter((item) => item.id !== row.id)])
    setDialog(null)
    refresh()
  }
  const toggleResidence = async (residence: ApiAccommodationResidence) => {
    try {
      const updated = await admissionsApi.updateAccommodationResidence(residence.id, {
        code: residence.code, name: residence.name, location: residence.location, active: !residence.active,
      })
      setResidences((current) => current.map((row) => row.id === updated.id ? updated : row))
      toast.success(`${residence.name} ${updated.active ? 'activated' : 'deactivated'}.`)
      refresh()
    } catch (caught) { toast.error(errorText(caught, 'Residence status could not be changed.')) }
  }
  const toggleRoom = async (room: ApiAccommodationRoom) => {
    try {
      const updated = await admissionsApi.updateAccommodationRoom(room.id, {
        residenceId: room.residenceId, roomNumber: room.roomNumber, roomType: room.roomType,
        capacity: room.capacity, feePerPeriod: room.feePerPeriod, currency: room.currency, active: !room.active,
      })
      setRooms((current) => current.map((row) => row.id === updated.id ? updated : row))
      toast.success(`Room ${room.roomNumber} ${updated.active ? 'activated' : 'deactivated'}.`)
      refresh()
    } catch (caught) { toast.error(errorText(caught, 'Room status could not be changed.')) }
  }

  if (!can('accommodation.view')) {
    return <Card className="permission-empty"><h2>Permission required</h2><p>Your role does not have access to residence management.</p></Card>
  }

  return <div className="accommodation-workspace module-workspace">
    <div className="module-toolbar">
      <nav className="staff-workspace-nav scholarship-tabs" aria-label="Accommodation sections">
        {sectionLinks.map(({ key, label, href, icon: Icon }) => <Link key={key} className={section === key ? 'active' : ''} to={href}><Icon size={15} />{label}</Link>)}
      </nav>
      <div className="toolbar-actions">
        <Button type="button" variant="outline" size="sm" disabled={loading} onClick={refresh}><RefreshCw size={14} /> Refresh</Button>
        {canWrite && section === 'residences' && <>
          <Button type="button" size="sm" onClick={() => setDialog({ kind: 'residence' })}><Building2 size={14} /> Add residence</Button>
          <Button type="button" size="sm" onClick={() => setDialog({ kind: 'room' })}><BedDouble size={14} /> Add room</Button>
          <Button type="button" size="sm" variant="outline" onClick={() => setDialog({ kind: 'bulk-rooms' })}><BedDouble size={14} /> Bulk generate rooms</Button>
        </>}
        {canWrite && section === 'applications' && <Button type="button" size="sm" onClick={() => setDialog({ kind: 'application' })}><ClipboardList size={14} /> New application</Button>}
        {canWrite && section === 'maintenance' && <Button type="button" size="sm" onClick={() => setDialog({ kind: 'maintenance' })}><Wrench size={14} /> Report maintenance</Button>}
      </div>
    </div>

    {loading ? section === 'overview' ? <OverviewSkeleton label="Loading accommodation overview" /> : <Card><ContentSkeleton label="Loading accommodation records" /></Card> :
      error ? <ErrorState title="Accommodation records unavailable" description={error} onRetry={refresh} /> :
      section === 'overview' ? <Overview overview={overview} residences={residences} applications={applications}
        allocations={allocations} maintenance={maintenance} /> :
      section === 'residences' ? <ResidenceInventory residences={residences} rooms={rooms} canWrite={canWrite}
        onEditResidence={(residence) => setDialog({ kind: 'residence', residence })}
        onEditRoom={(room) => setDialog({ kind: 'room', room })}
        onToggleResidence={(residence) => void toggleResidence(residence)}
        onToggleRoom={(room) => void toggleRoom(room)} /> :
      section === 'applications' ? <ApplicationQueue applications={applications} canWrite={canWrite}
        onAllocate={(application) => setDialog({ kind: 'allocation', application })}
        onReject={(application) => setDialog({ kind: 'reject', application })} /> :
      section === 'allocations' ? <AllocationList allocations={allocations} canManage={canManage}
        onView={(allocation) => setDialog({ kind: 'allocation-view', allocation })}
        onStatusChanged={(row) => {
          setAllocations((current) => current.map((item) => item.id === row.id ? row : item))
          refresh()
        }} /> :
      <MaintenanceList requests={maintenance} canWrite={canWrite}
        onUpdate={(request) => setDialog({ kind: 'maintenance-status', request })} />}

    {dialog?.kind === 'residence' && <ResidenceDialog residence={dialog.residence}
      onClose={() => setDialog(null)} onSaved={saveResidence} />}
    {dialog?.kind === 'room' && <RoomDialog room={dialog.room} residences={residences}
      onClose={() => setDialog(null)} onSaved={saveRoom} />}
    {dialog?.kind === 'bulk-rooms' && <BulkRoomsDialog residences={residences}
      onClose={() => setDialog(null)} onGenerated={() => { setDialog(null); refresh() }} />}
    {dialog?.kind === 'application' && <ApplicationDialog residences={residences}
      onClose={() => setDialog(null)} onSaved={(row) => { setApplications((current) => [row, ...current]); setDialog(null) }} />}
    {dialog?.kind === 'allocation' && <AllocationDialog application={dialog.application} rooms={rooms}
      activeResidenceIds={new Set(residences.filter((residence) => residence.active).map((residence) => residence.id))}
      onClose={() => setDialog(null)} onSaved={(row) => { setAllocations((current) => [row, ...current]); refresh(); setDialog(null) }} />}
    {dialog?.kind === 'allocation-view' && <AllocationViewDialog allocation={dialog.allocation}
      room={rooms.find((room) => room.id === dialog.allocation.roomId)}
      application={applications.find((application) => application.id === dialog.allocation.applicationId)}
      canViewFinance={canViewFinance} canLinkInvoice={canLinkInvoice}
      onClose={() => setDialog(null)} />}
    {dialog?.kind === 'reject' && <RejectDialog application={dialog.application}
      onClose={() => setDialog(null)} onSaved={(row) => { setApplications((current) => current.map((item) => item.id === row.id ? row : item)); setDialog(null) }} />}
    {dialog?.kind === 'maintenance' && <MaintenanceDialog rooms={rooms}
      onClose={() => setDialog(null)} onSaved={(row) => { setMaintenance((current) => [row, ...current]); setDialog(null) }} />}
    {dialog?.kind === 'maintenance-status' && <MaintenanceStatusDialog request={dialog.request}
      onClose={() => setDialog(null)} onSaved={(row) => { setMaintenance((current) => current.map((item) => item.id === row.id ? row : item)); setDialog(null) }} />}
  </div>
}

function Overview({ overview, residences, applications, allocations, maintenance }: {
  overview: ApiAccommodationOverview | null
  residences: ApiAccommodationResidence[]
  applications: ApiAccommodationApplication[]
  allocations: ApiAccommodationAllocation[]
  maintenance: ApiAccommodationMaintenance[]
}) {
  const [sortKey, setSortKey] = useState<'name' | 'location' | 'roomCount' | 'totalBeds' | 'occupiedBeds' | 'availableBeds' | 'active'>('name')
  const [sortDirection, setSortDirection] = useState<TableSortDirection>('ascending')
  const sortBy = (key: string) => {
    if (key === sortKey) setSortDirection((current) => current === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(key as typeof sortKey); setSortDirection('ascending') }
  }
  const sortedResidences = sortTableRows(residences, (residence) => sortKey === 'active'
    ? residence.active ? 'Active' : 'Inactive' : residence[sortKey], sortDirection)
  const occupancyPercent = overview && overview.totalBeds > 0
    ? Math.round((overview.occupiedBeds / overview.totalBeds) * 100)
    : 0
  const pendingApplications = applications.filter((application) => application.status === 'PENDING')
    .slice().sort((left, right) => left.createdAt.localeCompare(right.createdAt))
  const oldestPendingAge = pendingApplications.length
    ? Math.max(0, Math.floor((Date.now() - Date.parse(pendingApplications[0].createdAt)) / 86400000))
    : 0
  const metrics = [
    { label: 'Active residences', value: overview?.residenceCount ?? 0, detail: `${residences.length} configured`, icon: Building2, tone: 'blue' as const },
    { label: 'Bed capacity', value: overview?.totalBeds ?? 0, detail: `${occupancyPercent}% occupied · ${overview?.availableBeds ?? 0} available`, icon: BedDouble, tone: 'teal' as const },
    { label: 'Pending applications', value: overview?.pendingApplications ?? 0, detail: `${applications.length} applications`, icon: ClipboardList, tone: 'amber' as const },
    { label: 'Oldest pending request', value: `${oldestPendingAge} days`, detail: pendingApplications[0]?.reference ?? 'No pending requests', icon: CalendarDays, tone: oldestPendingAge > 0 ? 'amber' as const : 'teal' as const },
    { label: 'Residents checked in', value: overview?.checkedInResidents ?? 0, detail: `${allocations.length} allocations`, icon: UsersRound, tone: 'purple' as const },
    { label: 'Open maintenance', value: overview?.openMaintenanceRequests ?? 0, detail: `${maintenance.length} requests total`, icon: Wrench, tone: 'blue' as const },
  ]
  return <>
    <div className="stats-grid module-kpi-strip accommodation-kpis">{metrics.map((metric) =>
      <KpiCard key={metric.label} {...metric} value={String(metric.value)} />)}</div>
    {residences.length > 0 && (
      <Card className="module-table-card" style={{ marginBottom: 16 }}>
        <div className="table-card-head"><div><h4>Bed occupancy by residence</h4><p>Visual capacity utilization across active and configured residences.</p></div></div>
        <div className="module-analytics-bars" style={{ padding: '0 20px 20px' }}>
          {residences.map((residence) => {
            const pct = residence.totalBeds > 0 ? Math.min(100, Math.round((residence.occupiedBeds / residence.totalBeds) * 100)) : 0
            return (
              <div className="module-analytics-bar" key={residence.id}>
                <div className="module-analytics-bar-meta">
                  <span>{residence.name} ({residence.code})</span>
                  <strong>{residence.occupiedBeds} / {residence.totalBeds} beds ({pct}%)</strong>
                </div>
                <div className="module-analytics-track"><span style={{ width: `${pct}%` }} /></div>
              </div>
            )
          })}
        </div>
      </Card>
    )}
    <div className="accommodation-overview-grid">
      <Card className="module-table-card"><div className="table-card-head"><div><h4>Residence occupancy</h4><p>Live capacity and available bed counts.</p></div></div>
        {residences.length ? <div className="table-responsive"><table className="data-table"><thead><tr>
          <SortableTableHeader label="Residence" sortKey="name" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
          <SortableTableHeader label="Location" sortKey="location" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
          <SortableTableHeader label="Rooms" sortKey="roomCount" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
          <SortableTableHeader label="Beds" sortKey="totalBeds" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
          <SortableTableHeader label="Occupied" sortKey="occupiedBeds" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
          <SortableTableHeader label="Available" sortKey="availableBeds" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
          <SortableTableHeader label="Status" sortKey="active" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
        </tr></thead><tbody>
          {sortedResidences.map((residence) => <tr key={residence.id}><td><strong>{residence.name}</strong><small>{residence.code}</small></td><td>{residence.location}</td><td>{residence.roomCount}</td><td>{residence.totalBeds}</td><td>{residence.occupiedBeds}</td><td>{residence.availableBeds}</td><td><Badge tone={residence.active ? 'success' : 'neutral'}>{residence.active ? 'active' : 'inactive'}</Badge></td></tr>)}
        </tbody></table></div> : <EmptyState>No residences are configured yet.</EmptyState>}
      </Card>
      <Card className="module-table-card"><div className="table-card-head"><div><h4>Pending housing requests</h4><p>Oldest submissions first, with elapsed waiting time.</p></div></div>
        {pendingApplications.length ? <div className="table-responsive"><table className="data-table"><thead><tr><th>Reference</th><th>Student</th><th>Period</th><th>Submitted</th><th>Waiting</th></tr></thead><tbody>
          {pendingApplications.slice(0, 6).map((application) => <tr key={application.id}><td>{application.reference}</td><td><strong>{application.studentName}</strong><small>{application.studentNumber}</small></td><td>{application.academicYear} · {application.semester}</td><td>{dateLabel(application.createdAt)}</td><td>{Math.max(0, Math.floor((Date.now() - Date.parse(application.createdAt)) / 86400000))} days</td></tr>)}
        </tbody></table></div> : <EmptyState>No housing applications are awaiting review.</EmptyState>}
      </Card>
    </div>
  </>
}

function ResidenceInventory({ residences, rooms, canWrite, onEditResidence, onEditRoom, onToggleResidence, onToggleRoom }: {
  residences: ApiAccommodationResidence[]; rooms: ApiAccommodationRoom[]; canWrite: boolean
  onEditResidence: (residence: ApiAccommodationResidence) => void; onEditRoom: (room: ApiAccommodationRoom) => void
  onToggleResidence: (residence: ApiAccommodationResidence) => void; onToggleRoom: (room: ApiAccommodationRoom) => void
}) {
  const [residenceSortKey, setResidenceSortKey] = useState<'name' | 'location' | 'roomCount' | 'totalBeds' | 'occupiedBeds' | 'availableBeds' | 'active'>('name')
  const [residenceSortDirection, setResidenceSortDirection] = useState<TableSortDirection>('ascending')
  const [roomSortKey, setRoomSortKey] = useState<'roomNumber' | 'residenceName' | 'roomType' | 'capacity' | 'occupiedBeds' | 'availableBeds' | 'feePerPeriod' | 'active'>('roomNumber')
  const [roomSortDirection, setRoomSortDirection] = useState<TableSortDirection>('ascending')
  const sortedResidences = sortTableRows(residences, (residence) => residenceSortKey === 'active'
    ? residence.active ? 'Active' : 'Inactive' : residence[residenceSortKey], residenceSortDirection)
  const sortedRooms = sortTableRows(rooms, (room) => roomSortKey === 'active'
    ? room.active ? 'Active' : 'Inactive' : room[roomSortKey], roomSortDirection)
  const sortResidenceBy = (key: string) => {
    const nextKey = key as typeof residenceSortKey
    if (residenceSortKey === nextKey) setResidenceSortDirection((direction) => direction === 'ascending' ? 'descending' : 'ascending')
    else { setResidenceSortKey(nextKey); setResidenceSortDirection('ascending') }
  }
  const sortRoomBy = (key: string) => {
    const nextKey = key as typeof roomSortKey
    if (roomSortKey === nextKey) setRoomSortDirection((direction) => direction === 'ascending' ? 'descending' : 'ascending')
    else { setRoomSortKey(nextKey); setRoomSortDirection('ascending') }
  }
  return <div className="accommodation-inventory">
    <Card className="module-table-card"><div className="table-card-head"><div><h4>Residences</h4><p>Institution residences and live capacity.</p></div></div>
      {residences.length ? <div className="table-responsive"><table className="data-table"><thead><tr>
        <SortableTableHeader label="Residence" sortKey="name" activeSortKey={residenceSortKey} direction={residenceSortDirection} onSort={sortResidenceBy} />
        <SortableTableHeader label="Location" sortKey="location" activeSortKey={residenceSortKey} direction={residenceSortDirection} onSort={sortResidenceBy} />
        <SortableTableHeader label="Rooms" sortKey="roomCount" activeSortKey={residenceSortKey} direction={residenceSortDirection} onSort={sortResidenceBy} />
        <SortableTableHeader label="Capacity" sortKey="totalBeds" activeSortKey={residenceSortKey} direction={residenceSortDirection} onSort={sortResidenceBy} />
        <SortableTableHeader label="Occupied" sortKey="occupiedBeds" activeSortKey={residenceSortKey} direction={residenceSortDirection} onSort={sortResidenceBy} />
        <SortableTableHeader label="Available" sortKey="availableBeds" activeSortKey={residenceSortKey} direction={residenceSortDirection} onSort={sortResidenceBy} />
        <SortableTableHeader label="Status" sortKey="active" activeSortKey={residenceSortKey} direction={residenceSortDirection} onSort={sortResidenceBy} />
        {canWrite && <th />}</tr></thead><tbody>
        {sortedResidences.map((residence) => <tr key={residence.id}><td><strong>{residence.name}</strong><small>{residence.code}</small></td><td>{residence.location}</td><td>{residence.roomCount}</td><td>{residence.totalBeds}</td><td>{residence.occupiedBeds}</td><td>{residence.availableBeds}</td><td><Badge tone={residence.active ? 'success' : 'neutral'}>{residence.active ? 'active' : 'inactive'}</Badge></td>{canWrite && <td><TableRowActions actions={[
          { label: 'Edit residence', icon: Pencil, onClick: () => onEditResidence(residence) },
          { label: residence.active ? 'Deactivate residence' : 'Activate residence', icon: Power, tone: residence.active ? 'warning' : 'success', confirmMessage: `Are you sure you want to ${residence.active ? 'deactivate' : 'activate'} ${residence.name}?`, onClick: () => onToggleResidence(residence) },
        ]} /></td>}</tr>)}
      </tbody></table></div> : <EmptyState>No residences are configured.</EmptyState>}
    </Card>
    <Card className="module-table-card"><div className="table-card-head"><div><h4>Rooms & beds</h4><p>Room-level capacity, rates, and availability.</p></div></div>
      {rooms.length ? <div className="table-responsive"><table className="data-table"><thead><tr>
        <SortableTableHeader label="Room" sortKey="roomNumber" activeSortKey={roomSortKey} direction={roomSortDirection} onSort={sortRoomBy} />
        <SortableTableHeader label="Residence" sortKey="residenceName" activeSortKey={roomSortKey} direction={roomSortDirection} onSort={sortRoomBy} />
        <SortableTableHeader label="Type" sortKey="roomType" activeSortKey={roomSortKey} direction={roomSortDirection} onSort={sortRoomBy} />
        <SortableTableHeader label="Capacity" sortKey="capacity" activeSortKey={roomSortKey} direction={roomSortDirection} onSort={sortRoomBy} />
        <SortableTableHeader label="Occupied" sortKey="occupiedBeds" activeSortKey={roomSortKey} direction={roomSortDirection} onSort={sortRoomBy} />
        <SortableTableHeader label="Available" sortKey="availableBeds" activeSortKey={roomSortKey} direction={roomSortDirection} onSort={sortRoomBy} />
        <SortableTableHeader label="Rate / period" sortKey="feePerPeriod" activeSortKey={roomSortKey} direction={roomSortDirection} onSort={sortRoomBy} />
        <SortableTableHeader label="Status" sortKey="active" activeSortKey={roomSortKey} direction={roomSortDirection} onSort={sortRoomBy} />
        {canWrite && <th />}</tr></thead><tbody>
        {sortedRooms.map((room) => <tr key={room.id}><td><strong>{room.roomNumber}</strong></td><td>{room.residenceName}</td><td>{room.roomType}</td><td>{room.capacity}</td><td>{room.occupiedBeds}</td><td>{room.availableBeds}</td><td>{new Intl.NumberFormat(undefined, { style: 'currency', currency: room.currency }).format(room.feePerPeriod)}</td><td><Badge tone={room.active ? 'success' : 'neutral'}>{room.active ? 'active' : 'inactive'}</Badge></td>{canWrite && <td><TableRowActions actions={[
          { label: 'Edit room', icon: Pencil, onClick: () => onEditRoom(room) },
          { label: room.active ? 'Deactivate room' : 'Activate room', icon: Power, tone: room.active ? 'warning' : 'success', confirmMessage: `Are you sure you want to ${room.active ? 'deactivate' : 'activate'} room ${room.roomNumber}?`, onClick: () => onToggleRoom(room) },
        ]} /></td>}</tr>)}
      </tbody></table></div> : <EmptyState>No residence rooms are configured.</EmptyState>}
    </Card>
  </div>
}

function ApplicationQueue({ applications, canWrite, onAllocate, onReject }: {
  applications: ApiAccommodationApplication[]; canWrite: boolean
  onAllocate: (application: ApiAccommodationApplication) => void; onReject: (application: ApiAccommodationApplication) => void
}) {
  const [sortKey, setSortKey] = useState<'reference' | 'studentName' | 'academicYear' | 'preferredResidenceName' | 'requestNote' | 'status'>('reference')
  const [sortDirection, setSortDirection] = useState<TableSortDirection>('ascending')
  const sortedApplications = sortTableRows(applications, (application) => application[sortKey], sortDirection)
  const sortBy = (key: string) => {
    const nextKey = key as typeof sortKey
    if (sortKey === nextKey) setSortDirection((direction) => direction === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(nextKey); setSortDirection('ascending') }
  }
  return <Card className="module-table-card"><div className="table-card-head"><div><h4>Housing applications</h4><p>Review student requests and assign a room or record a decision.</p></div></div>
    {applications.length ? <div className="table-responsive"><table className="data-table"><thead><tr>
      <SortableTableHeader label="Reference" sortKey="reference" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Student" sortKey="studentName" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Academic period" sortKey="academicYear" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Preference" sortKey="preferredResidenceName" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Request" sortKey="requestNote" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Status" sortKey="status" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <th>Decision</th>{canWrite && <th>Actions</th>}</tr></thead><tbody>
      {sortedApplications.map((application) => <tr key={application.id}><td><strong>{application.reference}</strong><small>{new Date(application.createdAt).toLocaleDateString()}</small></td><td><strong>{application.studentName}</strong><small>{application.studentNumber}</small></td><td>{application.academicYear} · {application.semester}</td><td>{application.preferredResidenceName ?? 'No preference'}</td><td className="accommodation-note">{application.requestNote}</td><td><StatusBadge status={application.status} /></td><td>{application.decisionNote ?? '—'}</td>{canWrite && <td>{application.status === 'PENDING' ? <TableRowActions actions={[{ label: 'Allocate room', icon: Check, tone: 'success', onClick: () => onAllocate(application) }, { label: 'Reject application', icon: X, tone: 'danger', onClick: () => onReject(application) }]} /> : application.roomNumber ? `Room ${application.roomNumber}` : '—'}</td>}</tr>)}
    </tbody></table></div> : <EmptyState>No housing applications have been submitted.</EmptyState>}
  </Card>
}

function AllocationList({ allocations, canManage, onStatusChanged, onView }: {
  allocations: ApiAccommodationAllocation[]; canManage: boolean
  onStatusChanged: (allocation: ApiAccommodationAllocation) => void
  onView: (allocation: ApiAccommodationAllocation) => void
}) {
  const [busyId, setBusyId] = useState('')
  const [sortKey, setSortKey] = useState<'studentName' | 'residenceName' | 'academicYear' | 'checkInDate' | 'status'>('studentName')
  const [sortDirection, setSortDirection] = useState<TableSortDirection>('ascending')
  const sortedAllocations = sortTableRows(allocations, (allocation) => allocation[sortKey], sortDirection)
  const sortBy = (key: string) => {
    const nextKey = key as typeof sortKey
    if (sortKey === nextKey) setSortDirection((direction) => direction === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(nextKey); setSortDirection('ascending') }
  }
  const changeStatus = async (allocation: ApiAccommodationAllocation, checkIn: boolean) => {
    setBusyId(allocation.id)
    try {
      const updated = checkIn
        ? await admissionsApi.checkInAccommodationResident(allocation.id)
        : await admissionsApi.checkOutAccommodationResident(allocation.id)
      onStatusChanged(updated)
      toast.success(checkIn ? 'Resident checked in.' : 'Resident checked out.')
    } catch (caught) {
      toast.error(errorText(caught, 'Allocation status could not be updated.'))
    } finally { setBusyId('') }
  }
  return <Card className="module-table-card"><div className="table-card-head"><div><h4>Room allocations</h4><p>Resident assignment dates, room, and occupancy status.</p></div></div>
    {allocations.length ? <div className="table-responsive"><table className="data-table"><thead><tr>
      <SortableTableHeader label="Student" sortKey="studentName" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Residence / room" sortKey="residenceName" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Academic year" sortKey="academicYear" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Stay" sortKey="checkInDate" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Status" sortKey="status" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <th>Actions</th></tr></thead><tbody>
      {sortedAllocations.map((allocation) => <tr key={allocation.id}><td><strong>{allocation.studentName}</strong><small>{allocation.studentNumber}</small></td><td>{allocation.residenceName}<small>Room {allocation.roomNumber}</small></td><td>{allocation.academicYear}</td><td>{dateLabel(allocation.checkInDate)} – {dateLabel(allocation.checkOutDate)}</td><td><Badge tone={allocation.status === 'CHECKED_IN' ? 'success' : allocation.status === 'RESERVED' ? 'warning' : 'neutral'}>{allocation.status.replace(/_/g, ' ').toLowerCase()}</Badge></td><td><TableRowActions actions={[
        { label: 'View allocation details', icon: Eye, onClick: () => onView(allocation) },
        ...(canManage && allocation.status === 'RESERVED' ? [{ label: 'Check in resident', icon: Check, onClick: () => void changeStatus(allocation, true), disabled: busyId === allocation.id }] : []),
        ...(canManage && allocation.status === 'CHECKED_IN' ? [{ label: 'Check out resident', icon: X, onClick: () => void changeStatus(allocation, false), disabled: busyId === allocation.id }] : []),
      ]} /></td></tr>)}
    </tbody></table></div> : <EmptyState>No room allocations have been made.</EmptyState>}
  </Card>
}

function AllocationViewDialog({ allocation, room, application, canViewFinance, canLinkInvoice, onClose }: {
  allocation: ApiAccommodationAllocation; room?: ApiAccommodationRoom
  application?: ApiAccommodationApplication; canViewFinance: boolean; canLinkInvoice: boolean; onClose: () => void
}) {
  const statusTone = allocation.status === 'CHECKED_IN' ? 'success' : allocation.status === 'RESERVED' ? 'warning' : 'neutral'
  const [history, setHistory] = useState<ApiAccommodationAllocationHistory[]>([])
  const [historyLoading, setHistoryLoading] = useState(true)
  const [historyError, setHistoryError] = useState('')
  const [historyReloadKey, setHistoryReloadKey] = useState(0)
  const [linkedInvoice, setLinkedInvoice] = useState<ApiInvoice | null>(null)
  const [invoiceLoading, setInvoiceLoading] = useState(false)
  const [invoiceError, setInvoiceError] = useState('')
  const [invoiceOptions, setInvoiceOptions] = useState<ApiInvoice[]>([])
  const [invoiceOptionsLoading, setInvoiceOptionsLoading] = useState(false)
  const [invoiceOptionsError, setInvoiceOptionsError] = useState('')
  const [selectedInvoiceId, setSelectedInvoiceId] = useState('')
  const [invoiceActionError, setInvoiceActionError] = useState('')
  const [invoiceActionBusy, setInvoiceActionBusy] = useState(false)
  const [invoiceReloadKey, setInvoiceReloadKey] = useState(0)
  const [editingInvoiceLink, setEditingInvoiceLink] = useState(false)

  useEffect(() => {
    setSelectedInvoiceId('')
    setInvoiceActionError('')
    setEditingInvoiceLink(false)
  }, [allocation.id])

  useEffect(() => {
    let active = true
    setHistory([])
    setHistoryLoading(true)
    setHistoryError('')
    void admissionsApi.accommodationAllocationHistory(allocation.id)
      .then((rows) => { if (active) setHistory(rows) })
      .catch((caught: unknown) => {
        if (active) setHistoryError(errorText(caught, 'Allocation history could not be loaded.'))
      })
      .finally(() => { if (active) setHistoryLoading(false) })
    return () => { active = false }
  }, [allocation.id, historyReloadKey])

  useEffect(() => {
    let active = true
    setLinkedInvoice(null)
    setInvoiceError('')
    if (!canViewFinance) {
      setInvoiceLoading(false)
      return () => { active = false }
    }
    setInvoiceLoading(true)
    void admissionsApi.accommodationAllocationInvoice(allocation.id)
      .then((result) => { if (active) setLinkedInvoice(result.invoice) })
      .catch((caught: unknown) => {
        if (active) setInvoiceError(errorText(caught, 'Linked invoice details could not be loaded.'))
      })
      .finally(() => { if (active) setInvoiceLoading(false) })
    return () => { active = false }
  }, [allocation.id, canViewFinance, invoiceReloadKey])

  useEffect(() => {
    let active = true
    setInvoiceOptions([])
    setInvoiceOptionsError('')
    if (!canLinkInvoice) {
      setInvoiceOptionsLoading(false)
      return () => { active = false }
    }
    setInvoiceOptionsLoading(true)
    void admissionsApi.financeInvoices(allocation.studentId)
      .then((invoices) => {
        if (active) setInvoiceOptions(invoices.filter((invoice) =>
          invoice.academicPeriodId === allocation.academicPeriodId && invoice.status !== 'VOID'))
      })
      .catch((caught: unknown) => {
        if (active) setInvoiceOptionsError(errorText(caught, 'Eligible student invoices could not be loaded.'))
      })
      .finally(() => { if (active) setInvoiceOptionsLoading(false) })
    return () => { active = false }
  }, [allocation.studentId, allocation.academicPeriodId, canLinkInvoice, invoiceReloadKey])

  const linkInvoice = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!invoiceOptions.some((invoice) => invoice.id === selectedInvoiceId)) {
      setInvoiceActionError('Select a non-void invoice for this student and academic period.')
      return
    }
    setInvoiceActionBusy(true)
    setInvoiceActionError('')
    try {
      const result: ApiAccommodationInvoiceLink = await admissionsApi.linkAccommodationInvoice(
        allocation.id, selectedInvoiceId)
      setLinkedInvoice(result.invoice)
      setEditingInvoiceLink(false)
      setSelectedInvoiceId('')
      toast.success('Invoice linked to the room allocation.')
    } catch (caught) {
      setInvoiceActionError(errorText(caught, 'Invoice could not be linked to this allocation.'))
    } finally {
      setInvoiceActionBusy(false)
    }
  }

  return <ModalShell title={`Room allocation · ${allocation.studentName}`}
    description={`${allocation.studentNumber} · Room ${allocation.roomNumber}`}
    onClose={onClose} footer={<Button type="button" variant="outline" onClick={onClose}>Close</Button>}>
    <dl className="application-details-grid">
      <div className="application-detail-field"><dt>Student</dt><dd>{allocation.studentName}</dd></div>
      <div className="application-detail-field"><dt>Student number</dt><dd>{allocation.studentNumber}</dd></div>
      <div className="application-detail-field"><dt>Residence</dt><dd>{allocation.residenceName}</dd></div>
      <div className="application-detail-field"><dt>Room</dt><dd>{allocation.roomNumber}</dd></div>
      <div className="application-detail-field"><dt>Application reference</dt><dd>{application?.reference ?? 'Not available'}</dd></div>
      {room && <>
        <div className="application-detail-field"><dt>Room type</dt><dd>{room.roomType}</dd></div>
        <div className="application-detail-field"><dt>Room capacity</dt><dd>{room.capacity}</dd></div>
        <div className="application-detail-field"><dt>Current room rate per period</dt><dd>{new Intl.NumberFormat(undefined, { style: 'currency', currency: room.currency }).format(room.feePerPeriod)}</dd></div>
      </>}
      <div className="application-detail-field"><dt>Academic year</dt><dd>{allocation.academicYear}</dd></div>
      <div className="application-detail-field"><dt>Check-in date</dt><dd>{dateLabel(allocation.checkInDate)}</dd></div>
      <div className="application-detail-field"><dt>Check-out date</dt><dd>{dateLabel(allocation.checkOutDate)}</dd></div>
      <div className="application-detail-field"><dt>Occupancy status</dt><dd><Badge tone={statusTone}>{allocation.status.replace(/_/g, ' ').toLowerCase()}</Badge></dd></div>
      <div className="application-detail-field"><dt>Allocation recorded</dt><dd>{dateTimeLabel(allocation.createdAt)}</dd></div>
    </dl>
    <section className="application-details-history" aria-labelledby="allocation-history-heading">
      <h3 id="allocation-history-heading">Allocation history</h3>
      {historyLoading ? <p role="status">Loading allocation history...</p>
        : historyError ? <div role="alert"><p>{historyError}</p><Button type="button" variant="outline" onClick={() => setHistoryReloadKey((key) => key + 1)}>Retry</Button></div>
          : history.length ? <ol>{history.map((event) => <li key={event.id}>
            <strong>{event.action.replace(/_/g, ' ').toLowerCase()}</strong>
            <span>{event.actorName}</span>
            <time>{dateTimeLabel(event.occurredAt)}</time>
            <p>{event.details}</p>
          </li>)}</ol> : <p>No allocation history is recorded.</p>}
      <h3>Payment tracking</h3>
      {!canViewFinance ? <p>Finance permission is required to view invoice and payment status.</p>
        : invoiceLoading ? <p role="status">Loading linked invoice...</p>
          : invoiceError ? <div role="alert"><p>{invoiceError}</p><Button type="button" variant="outline" onClick={() => setInvoiceReloadKey((key) => key + 1)}>Retry</Button></div>
            : linkedInvoice ? <>
              <dl className="application-details-grid">
                <div className="application-detail-field"><dt>Linked invoice</dt><dd>{linkedInvoice.invoiceNumber}</dd></div>
                <div className="application-detail-field"><dt>Invoice status</dt><dd>{linkedInvoice.status}</dd></div>
                <div className="application-detail-field"><dt>Payment status</dt><dd>{invoicePaymentStatus(linkedInvoice)}</dd></div>
                <div className="application-detail-field"><dt>Invoice total</dt><dd>{linkedInvoice.totalAmount.toLocaleString()} {linkedInvoice.currency}</dd></div>
                {linkedInvoice.status === 'POSTED' && <>
                  <div className="application-detail-field"><dt>Paid</dt><dd>{Math.max(0, linkedInvoice.totalAmount - linkedInvoice.outstanding).toLocaleString()} {linkedInvoice.currency}</dd></div>
                  <div className="application-detail-field"><dt>Outstanding</dt><dd>{linkedInvoice.outstanding.toLocaleString()} {linkedInvoice.currency}</dd></div>
                </>}
                <div className="application-detail-field"><dt>Due date</dt><dd>{linkedInvoice.dueOn ? dateLabel(linkedInvoice.dueOn) : 'Not set'}</dd></div>
              </dl>
              {linkedInvoice.lines.length > 0 && <ul>{linkedInvoice.lines.map((line) => <li key={line.id}>
                {line.description} · {line.lineAmount.toLocaleString()} {linkedInvoice.currency}
              </li>)}</ul>}
              <p>The balance and payment status apply to the full linked invoice, including any other line items.</p>
              {canLinkInvoice && !editingInvoiceLink && <Button type="button" variant="outline" onClick={() => setEditingInvoiceLink(true)}>Change linked invoice</Button>}
            </> : <p>No invoice is linked to this allocation.</p>}
      {canLinkInvoice && !invoiceLoading && !invoiceError && (!linkedInvoice || editingInvoiceLink) && <div className="application-details-section">
        {!editingInvoiceLink && <p>Selecting an invoice only links existing finance records; it does not create or post a charge.</p>}
        {editingInvoiceLink && <p>Changing this link does not change the invoice or its payments.</p>}
        {invoiceOptionsLoading ? <p role="status">Loading eligible invoices...</p>
          : invoiceOptionsError ? <div role="alert"><p>{invoiceOptionsError}</p><Button type="button" variant="outline" onClick={() => setInvoiceReloadKey((key) => key + 1)}>Retry</Button></div>
            : invoiceOptions.length ? <form onSubmit={(event) => void linkInvoice(event)}>
              <label>Invoice for {allocation.academicYear}
                <select value={selectedInvoiceId} onChange={(event) => {
                  setSelectedInvoiceId(event.target.value)
                  setInvoiceActionError('')
                }} required>
                  <option value="">Select an invoice</option>
                  {invoiceOptions.map((invoice) => <option key={invoice.id} value={invoice.id}>
                    {invoice.invoiceNumber} · {invoice.lines.map((line) => line.description).join(', ')} · {invoice.status} · {invoice.status === 'POSTED'
                      ? `${invoice.outstanding.toLocaleString()} ${invoice.currency} outstanding`
                      : `${invoice.totalAmount.toLocaleString()} ${invoice.currency} total`}
                  </option>)}
                </select>
              </label>
              {invoiceActionError && <p role="alert">{invoiceActionError}</p>}
              <div className="live-module-action-row">
                <Button type="submit" loading={invoiceActionBusy}>{editingInvoiceLink ? 'Replace invoice link' : 'Link invoice'}</Button>
                {editingInvoiceLink && <Button type="button" variant="outline" onClick={() => {
                  setEditingInvoiceLink(false)
                  setInvoiceActionError('')
                  setSelectedInvoiceId('')
                }}>Cancel</Button>}
              </div>
            </form> : <p>No non-void invoices were found for this student and academic period.</p>}
      </div>}
    </section>
  </ModalShell>
}

function MaintenanceList({ requests, canWrite, onUpdate }: {
  requests: ApiAccommodationMaintenance[]; canWrite: boolean
  onUpdate: (request: ApiAccommodationMaintenance) => void
}) {
  const [sortKey, setSortKey] = useState<'residenceName' | 'title' | 'priority' | 'status' | 'createdAt' | 'resolutionNote'>('residenceName')
  const [sortDirection, setSortDirection] = useState<TableSortDirection>('ascending')
  const sortedRequests = sortTableRows(requests, (request) => request[sortKey], sortDirection)
  const sortBy = (key: string) => {
    const nextKey = key as typeof sortKey
    if (sortKey === nextKey) setSortDirection((direction) => direction === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(nextKey); setSortDirection('ascending') }
  }
  return <Card className="module-table-card"><div className="table-card-head"><div><h4>Residence maintenance</h4><p>Track reported issues through resolution and closure.</p></div></div>
    {requests.length ? <div className="table-responsive"><table className="data-table"><thead><tr>
      <SortableTableHeader label="Residence / room" sortKey="residenceName" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Issue" sortKey="title" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Priority" sortKey="priority" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Status" sortKey="status" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Reported" sortKey="createdAt" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Resolution" sortKey="resolutionNote" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      {canWrite && <th />}</tr></thead><tbody>
      {sortedRequests.map((request) => <tr key={request.id}><td>{request.residenceName}<small>Room {request.roomNumber}</small></td><td><strong>{request.title}</strong><small className="accommodation-note">{request.description}</small></td><td><Badge tone={request.priority === 'URGENT' || request.priority === 'HIGH' ? 'danger' : 'neutral'}>{request.priority.toLowerCase()}</Badge></td><td><Badge tone={request.status === 'RESOLVED' ? 'success' : request.status === 'CANCELLED' ? 'neutral' : 'warning'}>{request.status.replace(/_/g, ' ').toLowerCase()}</Badge></td><td>{new Date(request.createdAt).toLocaleDateString()}</td><td>{request.resolutionNote ?? '—'}</td>{canWrite && <td>{!['RESOLVED', 'CANCELLED'].includes(request.status) && <Button type="button" size="sm" variant="outline" onClick={() => onUpdate(request)}>Update</Button>}</td>}</tr>)}
    </tbody></table></div> : <EmptyState>No maintenance requests have been reported.</EmptyState>}
  </Card>
}

function StatusBadge({ status }: { status: string }) {
  return <Badge tone={status === 'APPROVED' ? 'success' : status === 'REJECTED' ? 'danger' : status === 'PENDING' ? 'warning' : 'neutral'}>{status.toLowerCase()}</Badge>
}

function EmptyState({ children }: { children: ReactNode }) {
  return <EmptyNotice>{children}</EmptyNotice>
}

function ResidenceDialog({ residence, onClose, onSaved }: {
  residence?: ApiAccommodationResidence; onClose: () => void; onSaved: (row: ApiAccommodationResidence) => void
}) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    const payload = { code: String(form.get('code')).trim(), name: String(form.get('name')).trim(),
      location: String(form.get('location')).trim(), active: form.get('active') === 'on' }
    setBusy(true); setError('')
    try {
      const saved = residence
        ? await admissionsApi.updateAccommodationResidence(residence.id, payload)
        : await admissionsApi.createAccommodationResidence(payload)
      onSaved(saved)
      toast.success(residence ? 'Residence updated.' : 'Residence created.')
    } catch (caught) { setError(errorText(caught, 'Residence could not be saved.')) }
    finally { setBusy(false) }
  }
  return <ModalShell title={residence ? 'Edit residence' : 'Add residence'} description="Create an institution residence that can hold rooms and allocations."
    onClose={onClose} footer={<><Button type="button" variant="ghost" onClick={onClose}>Cancel</Button><Button type="submit" form="accommodation-residence-form" loading={busy}>Save residence</Button></>}>
    {error && <FormError>{error}</FormError>}
    <form className="modal-form-grid" id="accommodation-residence-form" onSubmit={(event) => void submit(event)}>
      <label>Residence code<input name="code" required maxLength={30} defaultValue={residence?.code ?? ''} readOnly={Boolean(residence)} /></label>
      <label>Residence name<input name="name" required maxLength={150} defaultValue={residence?.name ?? ''} /></label>
      <label className="modal-form-wide">Location<input name="location" required maxLength={250} defaultValue={residence?.location ?? ''} /></label>
      <label className="modal-form-checkbox"><input type="checkbox" name="active" defaultChecked={residence?.active ?? true} /> Active for new applications and allocations</label>
    </form>
  </ModalShell>
}

function RoomDialog({ room, residences, onClose, onSaved }: {
  room?: ApiAccommodationRoom; residences: ApiAccommodationResidence[]; onClose: () => void
  onSaved: (row: ApiAccommodationRoom) => void
}) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    const payload = {
      residenceId: String(form.get('residenceId')), roomNumber: String(form.get('roomNumber')).trim(),
      roomType: String(form.get('roomType')).trim(), capacity: Number(form.get('capacity')),
      feePerPeriod: Number(form.get('feePerPeriod')), currency: String(form.get('currency')).trim().toUpperCase(),
      active: form.get('active') === 'on',
    }
    setBusy(true); setError('')
    try {
      const saved = room ? await admissionsApi.updateAccommodationRoom(room.id, payload)
        : await admissionsApi.createAccommodationRoom(payload)
      onSaved(saved)
      toast.success(room ? 'Room updated.' : 'Room created.')
    } catch (caught) { setError(errorText(caught, 'Room could not be saved.')) }
    finally { setBusy(false) }
  }
  const activeResidence = residences.some((residence) => residence.active)
  return <ModalShell title={room ? 'Edit room' : 'Add room'} description="Set bed capacity and the rate for one academic period."
    onClose={onClose} footer={<><Button type="button" variant="ghost" onClick={onClose}>Cancel</Button><Button type="submit" form="accommodation-room-form" disabled={!activeResidence} loading={busy}>Save room</Button></>}>
    {error && <FormError>{error}</FormError>}
    {!activeResidence && <FormError>Create or activate a residence before adding rooms.</FormError>}
    <form className="modal-form-grid" id="accommodation-room-form" onSubmit={(event) => void submit(event)}>
      <label className="modal-form-wide">Residence<select name="residenceId" required defaultValue={room?.residenceId ?? ''}>
        <option value="" disabled>Select a residence</option>{residences.map((residence) => <option key={residence.id} value={residence.id} disabled={!residence.active && residence.id !== room?.residenceId}>{residence.name} · {residence.code}</option>)}
      </select></label>
      <label>Room number<input name="roomNumber" required maxLength={30} defaultValue={room?.roomNumber ?? ''} /></label>
      <label>Room type<input name="roomType" required maxLength={40} defaultValue={room?.roomType ?? ''} placeholder="Single, shared…" /></label>
      <label>Bed capacity<input name="capacity" type="number" min="1" step="1" required defaultValue={room?.capacity ?? 1} /></label>
      <label>Fee per period<input name="feePerPeriod" type="number" min="0" step="0.01" required defaultValue={room?.feePerPeriod ?? 0} /></label>
      <label>Currency<input name="currency" required minLength={3} maxLength={3} pattern="[A-Za-z]{3}" defaultValue={room?.currency ?? 'UGX'} /></label>
      <label className="modal-form-checkbox"><input type="checkbox" name="active" defaultChecked={room?.active ?? true} /> Active for new allocations</label>
    </form>
  </ModalShell>
}

function BulkRoomsDialog({ residences, onClose, onGenerated }: {
  residences: ApiAccommodationResidence[]; onClose: () => void; onGenerated: () => void
}) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [wingPrefix, setWingPrefix] = useState('')
  const [separator, setSeparator] = useState('')
  const [startNumber, setStartNumber] = useState(1)
  const [endNumber, setEndNumber] = useState(50)
  const [zeroPad, setZeroPad] = useState(0)

  const formatRoom = (n: number) => {
    const num = zeroPad > 0 ? String(n).padStart(zeroPad, '0') : String(n)
    const p = wingPrefix.trim()
    return p ? `${p}${separator}${num}` : num
  }
  const count = endNumber >= startNumber ? endNumber - startNumber + 1 : 0
  const preview = count > 0
    ? [formatRoom(startNumber), count > 1 ? formatRoom(startNumber + 1) : null, count > 2 ? formatRoom(startNumber + 2) : null, count > 3 ? `… ${formatRoom(endNumber)}` : null]
        .filter(Boolean).join(', ')
    : 'Invalid range'

  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setBusy(true); setError('')
    try {
      const res = await admissionsApi.bulkCreateAccommodationRooms({
        residenceId: String(form.get('residenceId')),
        wingPrefix: wingPrefix.trim(),
        separator,
        startNumber,
        endNumber,
        zeroPad,
        roomType: String(form.get('roomType')).trim(),
        capacity: Number(form.get('capacity')),
        feePerPeriod: Number(form.get('feePerPeriod')),
        currency: String(form.get('currency')).trim().toUpperCase(),
        active: form.get('active') === 'on',
      })
      toast.success(`Created ${res.createdCount} room(s)${res.skippedCount > 0 ? ` (${res.skippedCount} existing skipped)` : ''}.`)
      onGenerated()
    } catch (caught) { setError(errorText(caught, 'Bulk room generation failed.')) }
    finally { setBusy(false) }
  }

  const activeResidence = residences.some((residence) => residence.active)
  return <ModalShell title="Bulk generate rooms" description="Generate a numbered range of rooms (e.g. 1–1000 or Wing A1–A100) in one batch. Existing room numbers are skipped automatically."
    onClose={onClose} footer={<><Button type="button" variant="ghost" onClick={onClose}>Cancel</Button><Button type="submit" form="bulk-accommodation-rooms-form" disabled={!activeResidence || count < 1 || count > 2000} loading={busy}>Generate {count > 0 ? `${count} room(s)` : ''}</Button></>}>
    {error && <FormError>{error}</FormError>}
    {!activeResidence && <FormError>Create or activate a residence before generating rooms.</FormError>}
    <form className="modal-form-grid" id="bulk-accommodation-rooms-form" onSubmit={(event) => void submit(event)}>
      <label className="modal-form-wide">Residence<select name="residenceId" required defaultValue="">
        <option value="" disabled>Select a residence</option>{residences.map((residence) => <option key={residence.id} value={residence.id} disabled={!residence.active}>{residence.name} · {residence.code}</option>)}
      </select></label>
      <label>Wing / Prefix <small>(optional)</small><input value={wingPrefix} onChange={(e) => setWingPrefix(e.target.value)} maxLength={20} placeholder="e.g. A, B, Wing A (or blank)" /></label>
      <label>Separator<select value={separator} onChange={(e) => setSeparator(e.target.value)}>
        <option value="">None (A1)</option>
        <option value="-">Hyphen (A-1)</option>
        <option value=" ">Space (A 1)</option>
      </select></label>
      <label>Start number<input type="number" min={0} max={100000} required value={startNumber} onChange={(e) => setStartNumber(Number(e.target.value))} /></label>
      <label>End number<input type="number" min={0} max={100000} required value={endNumber} onChange={(e) => setEndNumber(Number(e.target.value))} /></label>
      <label>Zero-padding<select value={zeroPad} onChange={(e) => setZeroPad(Number(e.target.value))}>
        <option value={0}>None (1, 2, 10)</option>
        <option value={2}>2 digits (01, 02)</option>
        <option value={3}>3 digits (001, 002)</option>
        <option value={4}>4 digits (0001, 0002)</option>
      </select></label>
      <label>Room type<input name="roomType" required maxLength={40} defaultValue="Shared" placeholder="Single, Shared…" /></label>
      <label>Bed capacity<input name="capacity" type="number" min="1" step="1" required defaultValue={2} /></label>
      <label>Fee per period<input name="feePerPeriod" type="number" min="0" step="0.01" required defaultValue={0} /></label>
      <label>Currency<input name="currency" required minLength={3} maxLength={3} pattern="[A-Za-z]{3}" defaultValue="UGX" /></label>
      <label className="modal-form-checkbox"><input type="checkbox" name="active" defaultChecked /> Active for new allocations</label>
      <div className="modal-form-wide"><small>Preview ({count} rooms, max 2,000 per batch): <strong>{preview}</strong></small></div>
    </form>
  </ModalShell>
}

function ApplicationDialog({ residences, onClose, onSaved }: {
  residences: ApiAccommodationResidence[]; onClose: () => void
  onSaved: (row: ApiAccommodationApplication) => void
}) {
  const [students, setStudents] = useState<ApiStudent[]>([])
  const [periods, setPeriods] = useState<ApiAcademicPeriod[]>([])
  const [studentQuery, setStudentQuery] = useState('')
  const [studentId, setStudentId] = useState('')
  const [studentsLoading, setStudentsLoading] = useState(true)
  const [periodsLoading, setPeriodsLoading] = useState(true)
  const [studentError, setStudentError] = useState('')
  const [periodError, setPeriodError] = useState('')
  const [formError, setFormError] = useState('')
  const [busy, setBusy] = useState(false)
  useEffect(() => {
    let active = true
    void admissionsApi.academicPeriods().then((rows) => {
      if (active) setPeriods(rows.filter((period) => period.active))
    }).catch((caught) => {
      if (active) setPeriodError(errorText(caught, 'Academic periods could not be loaded.'))
    }).finally(() => { if (active) setPeriodsLoading(false) })
    return () => { active = false }
  }, [])
  useEffect(() => {
    let active = true
    const timeout = window.setTimeout(() => {
      setStudentsLoading(true)
      setStudentError('')
      void admissionsApi.students(studentQuery, 'ACTIVE', 0, 25).then((studentPage) => {
        if (!active) return
        setStudents(studentPage.content)
      }).catch((caught) => {
        if (active) setStudentError(errorText(caught, 'Student options could not be loaded.'))
      }).finally(() => { if (active) setStudentsLoading(false) })
    }, 180)
    return () => { active = false; window.clearTimeout(timeout) }
  }, [studentQuery])
  const loading = studentsLoading || periodsLoading
  const error = studentError || periodError || formError

  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setBusy(true); setFormError('')
    try {
      const preferredResidenceId = String(form.get('preferredResidenceId') ?? '')
      const saved = await admissionsApi.createAccommodationApplication({
        studentId, academicPeriodId: String(form.get('academicPeriodId')),
        ...(preferredResidenceId ? { preferredResidenceId } : {}),
        requestNote: String(form.get('requestNote')).trim(),
      })
      onSaved(saved)
      toast.success('Housing application submitted.')
    } catch (caught) { setFormError(errorText(caught, 'Housing application could not be submitted.')) }
    finally { setBusy(false) }
  }
  return <ModalShell title="New housing application" description="Submit a request for an active student and academic period."
    onClose={onClose} footer={<><Button type="button" variant="ghost" onClick={onClose}>Cancel</Button><Button type="submit" form="accommodation-application-form" disabled={!studentId || loading || !periods.length} loading={busy}>Submit application</Button></>}>
    {error && <FormError>{error}</FormError>}
    {loading && <ContentSkeleton compact label="Loading students and academic periods" />}
    {!loading && !periods.length && <FormError>No active academic periods are configured.</FormError>}
    <form className="modal-form-grid" id="accommodation-application-form" onSubmit={(event) => void submit(event)}>
      <label className="modal-form-wide">Find active student<input value={studentQuery} onChange={(event) => { setStudentQuery(event.target.value); setStudentId('') }} placeholder="Search name or student number" autoComplete="off" /></label>
      <label className="modal-form-wide">Student<select value={studentId} onChange={(event) => setStudentId(event.target.value)} required>
        <option value="">Select a student</option>{students.map((student) => <option key={student.id} value={student.id}>{student.studentNumber} · {student.firstName} {student.lastName}</option>)}
      </select></label>
      <label>Academic period<select name="academicPeriodId" required defaultValue=""><option value="" disabled>Select a period</option>
        {periods.map((period) => <option key={period.id} value={period.id}>{period.academicYear} · {period.semester}</option>)}
      </select></label>
      <label>Preferred residence<select name="preferredResidenceId" defaultValue=""><option value="">No preference</option>
        {residences.filter((residence) => residence.active).map((residence) => <option key={residence.id} value={residence.id}>{residence.name}</option>)}
      </select></label>
      <label className="modal-form-wide">Request details<textarea name="requestNote" rows={4} maxLength={2000} required placeholder="Reason for requesting accommodation" /></label>
    </form>
  </ModalShell>
}

function AllocationDialog({ application, rooms, activeResidenceIds, onClose, onSaved }: {
  application: ApiAccommodationApplication; rooms: ApiAccommodationRoom[]; activeResidenceIds: Set<string>; onClose: () => void
  onSaved: (row: ApiAccommodationAllocation) => void
}) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const availableRooms = rooms.filter((room) => room.active && activeResidenceIds.has(room.residenceId) && room.availableBeds > 0
    && (!application.preferredResidenceId || room.residenceId === application.preferredResidenceId))
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setBusy(true); setError('')
    try {
      const row = await admissionsApi.allocateAccommodationRoom(application.id, {
        roomId: String(form.get('roomId')), checkInDate: String(form.get('checkInDate')),
        checkOutDate: String(form.get('checkOutDate')),
      })
      onSaved(row)
      toast.success('Room allocated.')
    } catch (caught) { setError(errorText(caught, 'Room allocation failed.')) }
    finally { setBusy(false) }
  }
  return <ModalShell title="Allocate room" description={`${application.studentName} · ${application.academicYear} ${application.semester}`}
    onClose={onClose} footer={<><Button type="button" variant="ghost" onClick={onClose}>Cancel</Button><Button type="submit" form="accommodation-allocation-form" disabled={!availableRooms.length} loading={busy}>Confirm allocation</Button></>}>
    {error && <FormError>{error}</FormError>}
    {!availableRooms.length && <FormError>No active rooms have available beds for this student's preference.</FormError>}
    <form className="modal-form-grid" id="accommodation-allocation-form" onSubmit={(event) => void submit(event)}>
      <label className="modal-form-wide">Available room<select name="roomId" required defaultValue="">
        <option value="" disabled>Select a room</option>{availableRooms.map((room) => <option key={room.id} value={room.id}>{room.residenceName} · {room.roomNumber} · {room.availableBeds} bed(s) available</option>)}
      </select></label>
      <label>Check-in date<input name="checkInDate" type="date" required defaultValue={new Date().toISOString().slice(0, 10)} /></label>
      <label>Check-out date<input name="checkOutDate" type="date" required /></label>
    </form>
  </ModalShell>
}

function RejectDialog({ application, onClose, onSaved }: {
  application: ApiAccommodationApplication; onClose: () => void
  onSaved: (row: ApiAccommodationApplication) => void
}) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const note = String(new FormData(event.currentTarget).get('decisionNote')).trim()
    setBusy(true); setError('')
    try {
      const row = await admissionsApi.rejectAccommodationApplication(application.id, note)
      onSaved(row)
      toast.success('Application rejected.')
    } catch (caught) { setError(errorText(caught, 'Application could not be rejected.')) }
    finally { setBusy(false) }
  }
  return <ModalShell title="Reject housing application" description={`${application.reference} · ${application.studentName}`}
    onClose={onClose} footer={<><Button type="button" variant="ghost" onClick={onClose}>Cancel</Button><Button type="submit" form="accommodation-reject-form" loading={busy}>Record rejection</Button></>}>
    {error && <FormError>{error}</FormError>}
    <form id="accommodation-reject-form" onSubmit={(event) => void submit(event)}>
      <label className="modal-form-wide">Decision reason<textarea name="decisionNote" rows={4} required maxLength={1000} /></label>
    </form>
  </ModalShell>
}

function MaintenanceDialog({ rooms, onClose, onSaved }: {
  rooms: ApiAccommodationRoom[]; onClose: () => void; onSaved: (row: ApiAccommodationMaintenance) => void
}) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const activeRooms = rooms.filter((room) => room.active)
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setBusy(true); setError('')
    try {
      const row = await admissionsApi.createAccommodationMaintenance({
        roomId: String(form.get('roomId')), title: String(form.get('title')).trim(),
        description: String(form.get('description')).trim(),
        priority: String(form.get('priority')) as ApiAccommodationMaintenance['priority'],
      })
      onSaved(row)
      toast.success('Maintenance request reported.')
    } catch (caught) { setError(errorText(caught, 'Maintenance request could not be created.')) }
    finally { setBusy(false) }
  }
  return <ModalShell title="Report maintenance" description="Record an issue against an existing residence room."
    onClose={onClose} footer={<><Button type="button" variant="ghost" onClick={onClose}>Cancel</Button><Button type="submit" form="accommodation-maintenance-form" disabled={!activeRooms.length} loading={busy}>Submit request</Button></>}>
    {error && <FormError>{error}</FormError>}
    {!activeRooms.length && <FormError>No active rooms are available to report against.</FormError>}
    <form className="modal-form-grid" id="accommodation-maintenance-form" onSubmit={(event) => void submit(event)}>
      <label className="modal-form-wide">Room<select name="roomId" required defaultValue=""><option value="" disabled>Select a room</option>
        {activeRooms.map((room) => <option key={room.id} value={room.id}>{room.residenceName} · {room.roomNumber}</option>)}
      </select></label>
      <label>Title<input name="title" required maxLength={180} /></label>
      <label>Priority<select name="priority" defaultValue="NORMAL"><option>LOW</option><option>NORMAL</option><option>HIGH</option><option>URGENT</option></select></label>
      <label className="modal-form-wide">Description<textarea name="description" rows={4} required maxLength={2000} /></label>
    </form>
  </ModalShell>
}

function MaintenanceStatusDialog({ request, onClose, onSaved }: {
  request: ApiAccommodationMaintenance; onClose: () => void; onSaved: (row: ApiAccommodationMaintenance) => void
}) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    const status = String(form.get('status')) as ApiAccommodationMaintenance['status']
    const resolutionNote = String(form.get('resolutionNote')).trim()
    setBusy(true); setError('')
    try {
      const row = await admissionsApi.updateAccommodationMaintenance(request.id, {
        status, ...(resolutionNote ? { resolutionNote } : {}),
      })
      onSaved(row)
      toast.success('Maintenance status updated.')
    } catch (caught) { setError(errorText(caught, 'Maintenance status could not be updated.')) }
    finally { setBusy(false) }
  }
  return <ModalShell title="Update maintenance request" description={`${request.residenceName} · Room ${request.roomNumber} · ${request.title}`}
    onClose={onClose} footer={<><Button type="button" variant="ghost" onClick={onClose}>Cancel</Button><Button type="submit" form="accommodation-maintenance-status-form" loading={busy}>Save update</Button></>}>
    {error && <FormError>{error}</FormError>}
    <form className="modal-form-grid" id="accommodation-maintenance-status-form" onSubmit={(event) => void submit(event)}>
      <label className="modal-form-wide">Status<select name="status" defaultValue={request.status === 'OPEN' ? 'IN_PROGRESS' : request.status}>
        <option value="IN_PROGRESS">IN_PROGRESS</option><option value="RESOLVED">RESOLVED</option><option value="CANCELLED">CANCELLED</option>
      </select></label>
      <label className="modal-form-wide">Resolution / update note<textarea name="resolutionNote" rows={4} maxLength={1000} required /></label>
    </form>
  </ModalShell>
}

function FormError({ children }: { children: ReactNode }) {
  return <p className="scholarship-form-error" role="alert">{children}</p>
}

export function StudentAccommodationPage() {
  const { can } = useAppContext()
  const canRequest = can('student:self:accommodation:write')
  const [residences, setResidences] = useState<ApiAccommodationResidence[]>([])
  const [periods, setPeriods] = useState<ApiAccommodationPeriod[]>([])
  const [applications, setApplications] = useState<ApiAccommodationApplication[]>([])
  const [allocations, setAllocations] = useState<ApiAccommodationAllocation[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    if (!can('student:self:read')) return
    let active = true
    setLoading(true); setError('')
    void Promise.all([
      admissionsApi.studentAccommodationResidences(),
      admissionsApi.studentAccommodationPeriods(),
      admissionsApi.studentAccommodationApplications(),
      admissionsApi.studentAccommodationAllocations(),
    ]).then(([residenceRows, periodRows, applicationRows, allocationRows]) => {
      if (!active) return
      setResidences(residenceRows)
      setPeriods(periodRows)
      setApplications(applicationRows)
      setAllocations(allocationRows)
    }).catch((caught) => {
      if (active) setError(errorText(caught, 'Your accommodation records could not be loaded.'))
    }).finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [can, reloadKey])

  if (!can('student:self:read')) {
    return <Card className="permission-empty"><h2>Student access required</h2><p>Sign in with a student account to manage your housing requests.</p></Card>
  }

  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    const preferredResidenceId = String(form.get('preferredResidenceId') ?? '')
    setBusy(true)
    try {
      const row = await admissionsApi.createStudentAccommodationApplication({
        academicPeriodId: String(form.get('academicPeriodId')),
        ...(preferredResidenceId ? { preferredResidenceId } : {}),
        requestNote: String(form.get('requestNote')).trim(),
      })
      setApplications((current) => [row, ...current])
      formElement.reset()
      toast.success('Housing request submitted.')
    } catch (caught) { toast.error(errorText(caught, 'Your housing request could not be submitted.')) }
    finally { setBusy(false) }
  }
  const withdraw = async (application: ApiAccommodationApplication) => {
    try {
      await admissionsApi.withdrawStudentAccommodationApplication(application.id)
      setApplications((current) => current.map((row) => row.id === application.id
        ? { ...row, status: 'WITHDRAWN' } : row))
      toast.success('Housing request withdrawn.')
    } catch (caught) { toast.error(errorText(caught, 'Your request could not be withdrawn.')) }
  }
  const hasApplicationPeriod = (periodId: string) => applications.some((application) =>
    application.academicPeriodId === periodId)

  return <div className="student-accommodation-workspace module-workspace">
    <div className="module-toolbar">
      <div><h2>My accommodation</h2><span>Submit a housing request and follow your room allocation.</span></div>
      <Button type="button" variant="outline" size="sm" disabled={loading} onClick={() => setReloadKey((key) => key + 1)}><RefreshCw size={14} /> Refresh</Button>
    </div>
    {error && <ErrorState title="Accommodation unavailable" description={error} onRetry={() => setReloadKey((key) => key + 1)} />}
    {loading ? <Card><ContentSkeleton label="Loading your accommodation records" /></Card> : <>
      <div className="accommodation-overview-grid student-accommodation-grid">
        <Card className="module-table-card"><div className="table-card-head"><div><h4>Request accommodation</h4><p>Choose an active academic period and optional residence preference.</p></div></div>
          {periods.length ? <form className="accommodation-student-form" onSubmit={(event) => void submit(event)}>
            <label>Academic period<select name="academicPeriodId" required defaultValue=""><option value="" disabled>Select a period</option>
              {periods.map((period) => <option key={period.id} value={period.id} disabled={hasApplicationPeriod(period.id)}>{period.academicYear} · {period.semester}{hasApplicationPeriod(period.id) ? ' · request already exists' : ''}</option>)}
            </select></label>
            <label>Preferred residence<select name="preferredResidenceId" defaultValue=""><option value="">No preference</option>
              {residences.map((residence) => <option key={residence.id} value={residence.id}>{residence.name} · {residence.availableBeds} available</option>)}
            </select></label>
            <label className="accommodation-student-wide">Request details<textarea name="requestNote" rows={4} required maxLength={2000} placeholder="Tell the accommodation office about your request." /></label>
            <Button type="submit" disabled={busy || !canRequest || periods.every((period) => hasApplicationPeriod(period.id))} loading={busy}>Submit housing request</Button>
          </form> : <EmptyState>No active academic periods are currently open for housing requests.</EmptyState>}
          {!canRequest && <p className="application-details-empty">Your account can view housing records but cannot submit requests.</p>}
        </Card>
        <Card className="module-table-card"><div className="table-card-head"><div><h4>My room allocations</h4><p>Check-in and stay dates for your assigned room.</p></div></div>
          {allocations.length ? <div className="student-accommodation-allocations">{allocations.map((allocation) => <div key={allocation.id} className="student-accommodation-allocation">
            <span className="accommodation-allocation-icon"><BedDouble size={18} /></span><div><strong>{allocation.residenceName} · Room {allocation.roomNumber}</strong><small>{allocation.academicYear} · {dateLabel(allocation.checkInDate)} – {dateLabel(allocation.checkOutDate)}</small></div>
            <Badge tone={allocation.status === 'CHECKED_IN' ? 'success' : allocation.status === 'RESERVED' ? 'warning' : 'neutral'}>{allocation.status.replace(/_/g, ' ').toLowerCase()}</Badge>
          </div>)}</div> : <EmptyState>No room allocations are associated with your account.</EmptyState>}
        </Card>
      </div>
      <Card className="module-table-card"><div className="table-card-head"><div><h4>My housing requests</h4><p>Application decisions and any assigned rooms.</p></div></div>
        {applications.length ? <div className="table-responsive"><table className="data-table"><thead><tr><th>Reference</th><th>Academic period</th><th>Preference</th><th>Status</th><th>Decision</th><th>Room</th><th /></tr></thead><tbody>
          {applications.map((application) => <tr key={application.id}><td><strong>{application.reference}</strong><small>{new Date(application.createdAt).toLocaleDateString()}</small></td><td>{application.academicYear} · {application.semester}</td><td>{application.preferredResidenceName ?? 'No preference'}</td><td><StatusBadge status={application.status} /></td><td>{application.decisionNote ?? 'Awaiting review'}</td><td>{application.roomNumber ? `Room ${application.roomNumber}` : '—'}</td><td>{canRequest && application.status === 'PENDING' && <Button type="button" size="sm" variant="outline" onClick={() => void withdraw(application)}>Withdraw</Button>}</td></tr>)}
        </tbody></table></div> : <EmptyState>You have not submitted a housing request.</EmptyState>}
      </Card>
    </>}
  </div>
}
