import { useEffect, useState, type FormEvent } from 'react'
import toast from 'react-hot-toast'
import {
  admissionsApi,
  type ApiStaff,
  type ApiStaffEmploymentStatus,
  type ApiStaffHistory,
} from '../admissions-api'
import { useAppContext } from '../app-context'
import { roles } from '../data'
import { Badge, Button, Card, TablePagination } from './ui'
import { ModalShell } from './ModuleWorkspace'

function statusLabel(status: ApiStaffEmploymentStatus) {
  return status.replace(/_/g, ' ').toLowerCase()
}

export function StaffManagement() {
  const { can } = useAppContext()
  const [query, setQuery] = useState('')
  const [rows, setRows] = useState<ApiStaff[]>([])
  const [history, setHistory] = useState<ApiStaffHistory[]>([])
  const [selected, setSelected] = useState<ApiStaff | null>(null)
  const [historyOpen, setHistoryOpen] = useState<ApiStaff | null>(null)
  const [createOpen, setCreateOpen] = useState(false)
  const [loading, setLoading] = useState(true)
  const [page, setPage] = useState(0)
  const [pageSize, setPageSize] = useState(25)
  const [total, setTotal] = useState(0)
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    if (!can('staff.view')) return
    let active = true
    setLoading(true)
    void admissionsApi.staff(query, page, pageSize)
      .then((result) => {
        if (!active) return
        setRows(result.content)
        setTotal(result.totalElements)
      })
      .catch((error) => toast.error(error instanceof Error ? error.message : 'Staff records could not be loaded.'))
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [query, page, pageSize, reloadKey, can])

  if (!can('staff.view')) {
    return <Card className="permission-empty"><h2>Permission required</h2><p>Your role does not have staff directory access.</p></Card>
  }

  const refresh = () => setReloadKey((current) => current + 1)
  const openHistory = async (staff: ApiStaff) => {
    setHistoryOpen(staff)
    setHistory([])
    try {
      setHistory(await admissionsApi.staffStatusHistory(staff.id))
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'Employment history could not be loaded.')
    }
  }

  return <>
    <div className="module-toolbar student-toolbar">
      <label className="toolbar-search"><input value={query} onChange={(event) => { setQuery(event.target.value); setPage(0) }} placeholder="Search staff name or email" aria-label="Search staff" /></label>
      <div className="toolbar-actions">
        {can('staff.manage') && <Button type="button" size="sm" onClick={() => setCreateOpen(true)}>Add staff</Button>}
      </div>
    </div>
    <Card className="module-table-card student-directory-card">
      <div className="table-card-head"><div><h2>Staff directory</h2><p>{total} staff accounts</p></div></div>
      {loading ? <p className="application-details-empty">Loading staff…</p> :
        <div className="table-responsive"><table className="data-table"><thead><tr><th>Employee</th><th>Name</th><th>Job title</th><th>Department</th><th>Employment</th><th>Roles</th><th aria-label="Actions" /></tr></thead>
          <tbody>{rows.length ? rows.map((staff) => <tr key={staff.id}>
            <td className="reference-code">{staff.employeeNumber}</td>
            <td><strong>{staff.firstName} {staff.lastName}</strong><small>{staff.email}</small></td>
            <td>{staff.jobTitle}</td><td>{staff.department ?? '—'}</td>
            <td><Badge tone={staff.accountActive ? 'success' : 'warning'}>{statusLabel(staff.employmentStatus)}</Badge>{!staff.accountActive && <small>Account inactive</small>}</td>
            <td>{staff.roles.join(', ')}</td>
            <td><div className="student-row-actions">
              {can('staff.manage') && <Button type="button" size="sm" variant="outline" onClick={() => setSelected(staff)}>Manage</Button>}
              <Button type="button" size="sm" variant="ghost" onClick={() => void openHistory(staff)}>History</Button>
            </div></td>
          </tr>) : <tr><td colSpan={7}>No staff records found.</td></tr>}</tbody>
        </table></div>}
      {total > 0 && <TablePagination page={page} pageSize={pageSize} total={total} onPageChange={setPage} onPageSizeChange={(size) => { setPageSize(size); setPage(0) }} label="Staff pages" />}
    </Card>

    {createOpen && <StaffCreateModal onClose={() => setCreateOpen(false)} onCreated={() => { setCreateOpen(false); refresh() }} />}
    {selected && <StaffManageModal staff={selected} onClose={() => setSelected(null)} onSaved={() => { setSelected(null); refresh() }} />}
    {historyOpen && <ModalShell title="Employment status history" description={`${historyOpen.firstName} ${historyOpen.lastName} · ${historyOpen.employeeNumber}`} onClose={() => setHistoryOpen(null)} footer={<Button type="button" variant="outline" onClick={() => setHistoryOpen(null)}>Close</Button>}>
      {history.length ? <ol className="student-status-timeline">{history.map((entry) => <li key={entry.id}><span className="student-timeline-marker" /><div><strong>{statusLabel(entry.newStatus)}</strong><time>{new Date(entry.changedAt).toLocaleString()}</time><p>{entry.reason}</p></div></li>)}</ol> : <p className="application-details-empty">No status history is available.</p>}
    </ModalShell>}
  </>
}

function StaffCreateModal({ onClose, onCreated }: { onClose: () => void; onCreated: () => void }) {
  const [submitting, setSubmitting] = useState(false)
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    const roleNames = String(form.get('roleName')).split(',').filter(Boolean)
    setSubmitting(true)
    try {
      await admissionsApi.createStaff({
        employeeNumber: String(form.get('employeeNumber')).trim(),
        firstName: String(form.get('firstName')).trim(),
        lastName: String(form.get('lastName')).trim(),
        email: String(form.get('email')).trim(),
        jobTitle: String(form.get('jobTitle')).trim(),
        department: String(form.get('department')).trim() || undefined,
        employmentType: String(form.get('employmentType')).trim(),
        startDate: String(form.get('startDate')),
        phone: String(form.get('phone')).trim() || undefined,
        roleNames,
      })
      toast.success('Staff account and profile created.')
      onCreated()
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'Staff account could not be created.')
    } finally {
      setSubmitting(false)
    }
  }
  return <ModalShell title="Add staff" description="Create a staff profile and assign one or more roles." onClose={onClose} footer={<><Button type="button" variant="ghost" onClick={onClose}>Cancel</Button><Button type="submit" form="staff-create" loading={submitting}>Create staff</Button></>}>
    <form className="modal-form-grid" id="staff-create" onSubmit={(event) => void submit(event)}>
      <label>Employee number<input name="employeeNumber" maxLength={30} required /></label>
      <label>First name<input name="firstName" maxLength={80} required /></label>
      <label>Last name<input name="lastName" maxLength={80} required /></label>
      <label>Email<input name="email" type="email" maxLength={180} required /></label>
      <label>Job title<input name="jobTitle" maxLength={100} required /></label>
      <label>Department<input name="department" maxLength={100} /></label>
      <label>Employment type<input name="employmentType" maxLength={30} defaultValue="FULL_TIME" required /></label>
      <label>Start date<input name="startDate" type="date" required /></label>
      <label>Phone<input name="phone" maxLength={40} /></label>
      <label>Role<select name="roleName" required>{roles.map((role) => <option key={role.name} value={role.name.replace(/ /g, '_').toUpperCase()}>{role.name}</option>)}</select></label>
    </form>
  </ModalShell>
}

function StaffManageModal({ staff, onClose, onSaved }: { staff: ApiStaff; onClose: () => void; onSaved: () => void }) {
  const [status, setStatus] = useState<ApiStaffEmploymentStatus>(staff.employmentStatus)
  const [reason, setReason] = useState('')
  const [saving, setSaving] = useState(false)

  const saveProfile = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setSaving(true)
    try {
      await admissionsApi.updateStaff(staff.id, {
        jobTitle: String(form.get('jobTitle')).trim(),
        department: String(form.get('department')).trim() || undefined,
        employmentType: String(form.get('employmentType')).trim(),
        phone: String(form.get('phone')).trim() || undefined,
        roleNames: [String(form.get('roleName'))],
      })
      toast.success('Staff profile updated.')
      onSaved()
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'Staff profile could not be updated.')
    } finally {
      setSaving(false)
    }
  }

  const saveStatus = async () => {
    if (!reason.trim()) {
      toast.error('A reason is required for staff status changes.')
      return
    }
    setSaving(true)
    try {
      await admissionsApi.changeStaffStatus(staff.id, status, reason.trim(),
        status === 'TERMINATED' ? new Date().toISOString().slice(0, 10) : undefined)
      toast.success('Staff status updated.')
      onSaved()
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'Staff status could not be updated.')
    } finally {
      setSaving(false)
    }
  }

  return <ModalShell title="Manage staff" description={`${staff.firstName} ${staff.lastName} · ${staff.employeeNumber}`} onClose={onClose} footer={<Button type="button" variant="ghost" onClick={onClose}>Close</Button>}>
    <form className="modal-form-grid" onSubmit={(event) => void saveProfile(event)}>
      <label>Job title<input name="jobTitle" defaultValue={staff.jobTitle} maxLength={100} required /></label>
      <label>Department<input name="department" defaultValue={staff.department ?? ''} maxLength={100} /></label>
      <label>Employment type<input name="employmentType" defaultValue={staff.employmentType} maxLength={30} required /></label>
      <label>Phone<input name="phone" defaultValue={staff.phone ?? ''} maxLength={40} /></label>
      <label>Role<select name="roleName" defaultValue={staff.roles[0] ?? ''}>{roles.map((role) => <option key={role.name} value={role.name.replace(/ /g, '_').toUpperCase()}>{role.name}</option>)}</select></label>
      <div className="modal-form-wide"><Button type="submit" loading={saving}>Save profile and role</Button></div>
    </form>
    <div className="modal-form-grid">
      <label>Employment status<select value={status} onChange={(event) => setStatus(event.target.value as ApiStaffEmploymentStatus)}><option value="ACTIVE">Active</option><option value="ON_LEAVE">On leave</option><option value="SUSPENDED">Suspended</option><option value="TERMINATED">Terminated</option></select></label>
      <label className="modal-form-wide">Reason<textarea value={reason} onChange={(event) => setReason(event.target.value)} maxLength={1000} rows={3} required /></label>
      <div className="modal-form-wide"><Button type="button" variant="outline" loading={saving} onClick={() => void saveStatus()}>Apply status</Button></div>
    </div>
  </ModalShell>
}
