import { useEffect, useMemo, useState, type FormEvent } from 'react'
import { Download, History, KeyRound, Pencil, Plus, Search, ShieldCheck, Trash2, UsersRound, X } from 'lucide-react'
import toast from 'react-hot-toast'
import { confirmAction } from '../../lib/alerts'
import { admissionsApi, type ApiIdentityAuditHistory, type ApiIdentityRoleHistory, type ApiIdentityUser, type ApiPage, type ApiPermission, type ApiRoleApprovalRequest, type ApiRoleTemplate } from '../../admissions-api'
import { Badge, Button, Card, ContentSkeleton, EmptyNotice, SortableTableHeader, sortTableRows, TablePagination, TableSkeleton, ToolbarSearch, type TableSortDirection } from '../shared/ui'

const privilegedPermissionCodes = new Set([
  'user:write', 'institution:write', 'finance:approve', 'procurement:approve',
  'scholarships:approve', 'communications:approve', 'documents:approve',
  'student:lifecycle:approve', 'welfare:manage', 'administration:read',
  'administration:manage', 'audit:read',
])
const platformAdminPermissionCodes = new Set(['user:write', 'institution:write', 'administration:manage'])
const separationOfDutiesPairs = [
  ['finance:write', 'finance:approve'],
  ['procurement:manage', 'procurement:approve'],
  ['communications:write', 'communications:approve'],
  ['scholarships:write', 'scholarships:approve'],
] as const

function findDutyConflict(permissionCodes: Iterable<string>) {
  const permissions = new Set(permissionCodes)
  return separationOfDutiesPairs.find(([maker, approver]) => permissions.has(maker) && permissions.has(approver)) ?? null
}

function errorText(error: unknown, fallback: string) {
  return error instanceof Error ? error.message : fallback
}

function dateTime(value: string) {
  return new Date(value).toLocaleString()
}

function isSensitiveRole(role: ApiRoleTemplate) {
  return role.name === 'SUPER_ADMINISTRATOR'
    || role.permissionCodes.some((code) => privilegedPermissionCodes.has(code))
}

function permissionLabel(permission: ApiPermission) {
  return permission.description || permission.code
}

export function UsersRolesPage() {
  const [roles, setRoles] = useState<ApiRoleTemplate[]>([])
  const [permissions, setPermissions] = useState<ApiPermission[]>([])
  const [userPage, setUserPage] = useState<ApiPage<ApiIdentityUser> | null>(null)
  const [selectedRoleName, setSelectedRoleName] = useState('')
  const [comparisonRoleName, setComparisonRoleName] = useState('')
  const [selectedUserId, setSelectedUserId] = useState('')
  const [selectedPermissionCode, setSelectedPermissionCode] = useState('')
  const [roleQuery, setRoleQuery] = useState('')
  const [userQuery, setUserQuery] = useState('')
  const [userStatusFilter, setUserStatusFilter] = useState<'' | 'active' | 'inactive'>('')
  const [userRoleFilter, setUserRoleFilter] = useState('')
  const [userPageNumber, setUserPageNumber] = useState(0)
  const [userPageSize, setUserPageSize] = useState(25)
  const [userSort, setUserSort] = useState<'name' | 'email' | 'status'>('name')
  const [userSortDirection, setUserSortDirection] = useState<TableSortDirection>('ascending')
  const [approvalStatusFilter, setApprovalStatusFilter] = useState('PENDING')
  const [approvalQuery, setApprovalQuery] = useState('')
  const [approvalPage, setApprovalPage] = useState(0)
  const [approvalPageSize, setApprovalPageSize] = useState(10)
  const [roleSortKey, setRoleSortKey] = useState<'name' | 'permissions'>('name')
  const [roleSortDirection, setRoleSortDirection] = useState<TableSortDirection>('ascending')
  const [approvalSortKey, setApprovalSortKey] = useState<'requestedAt' | 'accountName' | 'status'>('requestedAt')
  const [approvalSortDirection, setApprovalSortDirection] = useState<TableSortDirection>('descending')
  const [permissionSortKey, setPermissionSortKey] = useState<'code' | 'description'>('code')
  const [permissionSortDirection, setPermissionSortDirection] = useState<TableSortDirection>('ascending')
  const [loading, setLoading] = useState(true)
  const [platformAdmin, setPlatformAdmin] = useState(false)
  const [currentUserId, setCurrentUserId] = useState('')
  const [approvalRequests, setApprovalRequests] = useState<ApiRoleApprovalRequest[]>([])
  const [approvalNotes, setApprovalNotes] = useState<Record<string, string>>({})
  const [approvalsLoading, setApprovalsLoading] = useState(false)
  const [usersLoading, setUsersLoading] = useState(true)
  const [error, setError] = useState('')
  const [historyError, setHistoryError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)
  const [roleHistory, setRoleHistory] = useState<ApiIdentityAuditHistory[]>([])
  const [userHistory, setUserHistory] = useState<ApiIdentityRoleHistory[]>([])
  const [userApprovalHistory, setUserApprovalHistory] = useState<ApiRoleApprovalRequest[]>([])
  const [permissionHistory, setPermissionHistory] = useState<ApiIdentityAuditHistory[]>([])
  const [draftRoles, setDraftRoles] = useState<string[]>([])
  const [roleChangeReason, setRoleChangeReason] = useState('')
  const [sensitiveConfirmations, setSensitiveConfirmations] = useState<Record<string, string>>({})
  const [savingRoleAssignment, setSavingRoleAssignment] = useState(false)
  const [inviteOpen, setInviteOpen] = useState(false)
  const [activeTab, setActiveTab] = useState<'roles' | 'users' | 'approvals' | 'permissions'>('roles')
  const [inviting, setInviting] = useState(false)
  const [roleEditor, setRoleEditor] = useState<ApiRoleTemplate | null | false>(false)
  const [permissionEditor, setPermissionEditor] = useState<ApiPermission | null | false>(false)
  const [editorName, setEditorName] = useState('')
  const [editorDescription, setEditorDescription] = useState('')
  const [editorPermissions, setEditorPermissions] = useState<string[]>([])
  const [savingEditor, setSavingEditor] = useState(false)
  const [inviteError, setInviteError] = useState('')

  const selectedRole = roles.find((item) => item.name === selectedRoleName) ?? null
  const comparisonRole = roles.find((item) => item.name === comparisonRoleName) ?? null
  const selectedUser = userPage?.content.find((item) => item.id === selectedUserId) ?? null
  const selectedPermission = permissions.find((item) => item.code === selectedPermissionCode) ?? null
  const filteredRoles = roles.filter((item) =>
    `${item.displayName} ${item.description}`.toLowerCase().includes(roleQuery.toLowerCase()))
  const sortedRoles = sortTableRows(filteredRoles, (role) => roleSortKey === 'name'
    ? role.displayName : role.permissionCodes.length, roleSortDirection)
  const sortedApprovalRequests = sortTableRows(approvalRequests, (request) => ({
    requestedAt: request.requestedAt, accountName: request.accountName, status: request.status,
  }[approvalSortKey]), approvalSortDirection)
  const sortedPermissions = sortTableRows(permissions, (permission) =>
    permission[permissionSortKey], permissionSortDirection)
  const addedSensitiveRoles = roles.filter((item) =>
    isSensitiveRole(item) && draftRoles.includes(item.name) && !selectedUser?.roleNames.includes(item.name))
  const currentUserRoleNames = selectedUser?.roleNames ?? []
  const roleDiff = useMemo(() => ({
    added: draftRoles.filter((name) => !currentUserRoleNames.includes(name)),
    removed: currentUserRoleNames.filter((name) => !draftRoles.includes(name)),
  }), [currentUserRoleNames, draftRoles])
  const assignmentConflict = draftRoles.includes('SUPER_ADMINISTRATOR') ? null : findDutyConflict(draftRoles
    .flatMap((name) => roles.find((role) => role.name === name)?.permissionCodes ?? []))
  const roleEditorConflict = findDutyConflict(editorPermissions)

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    Promise.all([admissionsApi.roles(), admissionsApi.permissions(), admissionsApi.currentUser()])
      .then(([loadedRoles, loadedPermissions, currentUser]) => {
        if (!active) return
        setRoles(loadedRoles)
        setPermissions(loadedPermissions)
        setPlatformAdmin(currentUser.roles.includes('SUPER_ADMINISTRATOR'))
        setCurrentUserId(currentUser.id)
        setSelectedRoleName((current) => loadedRoles.some((item) => item.name === current)
          ? current : loadedRoles[0]?.name ?? '')
        setComparisonRoleName((current) => loadedRoles.some((item) => item.name === current)
          ? current : loadedRoles[1]?.name ?? loadedRoles[0]?.name ?? '')
        setSelectedPermissionCode((current) => loadedPermissions.some((item) => item.code === current)
          ? current : loadedPermissions[0]?.code ?? '')
      })
      .catch((caught) => { if (active) setError(errorText(caught, 'Roles and permissions could not be loaded.')) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [reloadKey])

  useEffect(() => {
    if (!platformAdmin) {
      setApprovalRequests([])
      return
    }
    let active = true
    setApprovalsLoading(true)
    admissionsApi.roleAssignmentApprovals({
      status: approvalStatusFilter || undefined,
      query: approvalQuery || undefined,
    })
      .then((requests) => { if (active) setApprovalRequests(requests) })
      .catch((caught) => { if (active) setHistoryError(errorText(caught, 'Privileged role approvals could not be loaded.')) })
      .finally(() => { if (active) setApprovalsLoading(false) })
    return () => { active = false }
  }, [platformAdmin, approvalStatusFilter, approvalQuery, reloadKey])

  useEffect(() => {
    let active = true
    const timer = window.setTimeout(() => {
      setUsersLoading(true)
      admissionsApi.identityUsers(userQuery, userPageNumber, userPageSize, {
        active: userStatusFilter === '' ? undefined : userStatusFilter === 'active',
        roleName: userRoleFilter || undefined,
      }, userSort, userSortDirection === 'ascending' ? 'asc' : 'desc')
        .then((page) => {
          if (!active) return
          setUserPage(page)
          setSelectedUserId((current) => page.content.some((item) => item.id === current)
            ? current : page.content[0]?.id ?? '')
        })
        .catch((caught) => { if (active) setError(errorText(caught, 'User accounts could not be loaded.')) })
        .finally(() => { if (active) setUsersLoading(false) })
    }, 180)
    return () => { active = false; window.clearTimeout(timer) }
  }, [userQuery, userPageNumber, userPageSize, userStatusFilter, userRoleFilter, userSort, userSortDirection, reloadKey])

  const sortUsersBy = (key: string) => {
    if (key === userSort) setUserSortDirection((current) => current === 'ascending' ? 'descending' : 'ascending')
    else {
      setUserSort(key as typeof userSort)
      setUserSortDirection('ascending')
    }
    setUserPageNumber(0)
  }

  useEffect(() => {
    if (!selectedUser) {
      setDraftRoles([])
      setUserHistory([])
      setUserApprovalHistory([])
      return
    }
    setDraftRoles([...selectedUser.roleNames])
    setRoleChangeReason('')
    setSensitiveConfirmations({})
    let active = true
    admissionsApi.identityUserRoleHistory(selectedUser.id)
      .then((history) => { if (active) setUserHistory(history) })
      .catch((caught) => { if (active) setHistoryError(errorText(caught, 'Account role history could not be loaded.')) })
    admissionsApi.identityUserRoleApprovalHistory(selectedUser.id)
      .then((history) => { if (active) setUserApprovalHistory(history) })
      .catch((caught) => { if (active) setHistoryError(errorText(caught, 'Privileged role approval history could not be loaded.')) })
    return () => { active = false }
  }, [selectedUser?.id, reloadKey])

  useEffect(() => {
    if (!selectedRole) {
      setRoleHistory([])
      return
    }
    let active = true
    admissionsApi.roleHistory(selectedRole.name)
      .then((history) => { if (active) setRoleHistory(history) })
      .catch((caught) => { if (active) setHistoryError(errorText(caught, 'Role permission history could not be loaded.')) })
    return () => { active = false }
  }, [selectedRole?.name, reloadKey])

  useEffect(() => {
    if (!selectedPermission) {
      setPermissionHistory([])
      return
    }
    let active = true
    admissionsApi.permissionHistory(selectedPermission.code)
      .then((history) => { if (active) setPermissionHistory(history) })
      .catch((caught) => { if (active) setHistoryError(errorText(caught, 'Permission history could not be loaded.')) })
    return () => { active = false }
  }, [selectedPermission?.code, reloadKey])

  const reload = () => setReloadKey((key) => key + 1)

  const openRoleEditor = (role: ApiRoleTemplate | null) => {
    setRoleEditor(role)
    setEditorName(role?.displayName ?? '')
    setEditorDescription(role?.description ?? '')
    setEditorPermissions(role ? [...role.permissionCodes] : [])
  }

  const saveRoleTemplate = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (roleEditor === false) return
    setSavingEditor(true)
    try {
      const payload = {
        name: editorName.trim(),
        description: editorDescription.trim(),
        permissionCodes: editorPermissions,
      }
      const saved = roleEditor
        ? await admissionsApi.updateRole(roleEditor.name, payload)
        : await admissionsApi.createRole(payload)
      setSelectedRoleName(saved.name)
      setRoleEditor(false)
      reload()
      toast.success(roleEditor ? 'Role template updated.' : 'Role template created.')
    } catch (caught) {
      toast.error(errorText(caught, 'Role template could not be saved.'))
    } finally {
      setSavingEditor(false)
    }
  }

  const savePermission = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (permissionEditor === false) return
    const code = String(new FormData(event.currentTarget).get('code')).trim()
    const description = String(new FormData(event.currentTarget).get('description')).trim()
    setSavingEditor(true)
    try {
      const saved = permissionEditor
        ? await admissionsApi.updatePermission(permissionEditor.code, { code, description })
        : await admissionsApi.createPermission({ code, description })
      setSelectedPermissionCode(saved.code)
      setPermissionEditor(false)
      reload()
      toast.success(permissionEditor ? 'Permission updated.' : 'Permission created.')
    } catch (caught) {
      toast.error(errorText(caught, 'Permission could not be saved.'))
    } finally {
      setSavingEditor(false)
    }
  }

  const deletePermission = async (permission: ApiPermission) => {
    const ok = await confirmAction({
      title: `Delete permission ${permission.code}?`,
      text: 'It must not be assigned to any role.',
      confirmText: 'Delete permission',
      tone: 'danger',
    })
    if (!ok) return
    try {
      await admissionsApi.deletePermission(permission.code)
      setSelectedPermissionCode('')
      reload()
      toast.success('Permission deleted.')
    } catch (caught) {
      toast.error(errorText(caught, 'Permission could not be deleted.'))
    }
  }

  const deleteRole = async (role: ApiRoleTemplate) => {
    if (role.systemRole) return
    const ok = await confirmAction({
      title: `Delete ${role.displayName}?`,
      text: 'This custom role template will be permanently removed.',
      confirmText: 'Delete role',
      tone: 'danger',
    })
    if (!ok) return
    try {
      await admissionsApi.deleteRole(role.name)
      setSelectedRoleName('')
      reload()
      toast.success('Role template deleted.')
    } catch (caught) {
      toast.error(errorText(caught, 'Role template could not be deleted.'))
    }
  }

  const saveUserRoles = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!selectedUser || savingRoleAssignment) return
    setSavingRoleAssignment(true)
    try {
      const updated = await admissionsApi.updateIdentityUserRoles(selectedUser.id, {
        expectedRoleNames: [...selectedUser.roleNames].sort(),
        roleNames: [...draftRoles].sort(),
        reason: roleChangeReason.trim(),
        sensitiveRoleConfirmations: Object.values(sensitiveConfirmations),
      })
      if (updated.approvalRequired) {
        toast.success('Privileged role assignment submitted for independent Super Administrator approval.')
      } else {
        const updatedUser = updated.user
        if (!updatedUser) throw new Error('Role assignment response did not include the updated account.')
        setUserPage((current) => current ? {
          ...current,
          content: current.content.map((user) => user.id === updatedUser.id ? updatedUser : user),
        } : current)
        toast.success('Account roles updated and recorded in the audit history.')
      }
      setRoleChangeReason('')
      setSensitiveConfirmations({})
      reload()
    } catch (caught) {
      toast.error(errorText(caught, 'Account roles could not be updated.'))
    } finally {
      setSavingRoleAssignment(false)
    }
  }

  const decideApproval = async (request: ApiRoleApprovalRequest, approved: boolean) => {
    const note = (approvalNotes[request.id] ?? '').trim()
    if (!note) {
      toast.error('A decision note is required.')
      return
    }
    try {
      await admissionsApi.decideRoleAssignmentApproval(request.id, approved, note)
      setApprovalNotes((current) => ({ ...current, [request.id]: '' }))
      reload()
      toast.success(approved ? 'Privileged role assignment approved.' : 'Privileged role assignment rejected.')
    } catch (caught) {
      toast.error(errorText(caught, 'Role assignment approval could not be recorded.'))
    }
  }

  const submitInvite = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (inviting) return
    const form = new FormData(event.currentTarget)
    setInviting(true)
    setInviteError('')
    try {
      const result = await admissionsApi.inviteUser({
        email: String(form.get('email')).trim(),
        firstName: String(form.get('firstName')).trim(),
        lastName: String(form.get('lastName')).trim(),
        roleName: String(form.get('roleName')),
      })
      toast.success(result.message)
      setInviteOpen(false)
      reload()
    } catch (caught) {
      setInviteError(errorText(caught, 'The invitation could not be sent.'))
    } finally {
      setInviting(false)
    }
  }

  const exportMatrix = () => {
    if (!selectedRole) return
    const matrix = permissions.map((permission) => ({
      code: permission.code,
      description: permission.description,
      selectedRoleGranted: selectedRole.permissionCodes.includes(permission.code),
      comparisonRoleGranted: comparisonRole?.permissionCodes.includes(permission.code) ?? false,
    }))
    const blob = new Blob([JSON.stringify({
      role: selectedRole.displayName,
      comparedRole: comparisonRole?.displayName ?? null,
      matrix,
    }, null, 2)], { type: 'application/json' })
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `${selectedRole.name.toLowerCase()}-permission-matrix.json`
    link.rel = 'noopener'
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    window.setTimeout(() => URL.revokeObjectURL(url), 0)
  }

  const permissionOnlyToSelected = permissions.filter((item) =>
    selectedRole?.permissionCodes.includes(item.code)
      && !comparisonRole?.permissionCodes.includes(item.code))
  const permissionOnlyToCompared = permissions.filter((item) =>
    comparisonRole?.permissionCodes.includes(item.code)
      && !selectedRole?.permissionCodes.includes(item.code))

  return <>
    <div className="module-toolbar">
      {activeTab === 'roles' && <ToolbarSearch value={roleQuery} onChange={setRoleQuery} placeholder="Search role templates" ariaLabel="Search role templates" />}
      <div className="toolbar-actions">
        <Button type="button" variant="outline" size="sm" onClick={() => openRoleEditor(null)}><Plus size={15} /> Create role</Button>
        {platformAdmin && <Button type="button" variant="outline" size="sm" onClick={() => setPermissionEditor(null)}><ShieldCheck size={15} /> Add permission</Button>}
        <Button type="button" variant="outline" size="sm" onClick={() => setInviteOpen((open) => !open)}><UsersRound size={15} /> Invite user</Button>
        <Button type="button" size="sm" exportFormat="json" onClick={exportMatrix} disabled={!selectedRole}><Download size={15} /> Export comparison</Button>
      </div>
    </div>

    {error && <Card className="user-invite-card"><p role="alert">{error}</p><Button type="button" variant="outline" onClick={reload}>Retry</Button></Card>}

    <nav className="live-module-tabs users-roles-tabs" aria-label="Users and roles sections" role="tablist">
      <button type="button" role="tab" aria-selected={activeTab === 'roles'}
        className={`live-module-tab${activeTab === 'roles' ? ' active' : ''}`}
        onClick={() => setActiveTab('roles')}><ShieldCheck size={15} /> Roles &amp; permissions ({roles.length})</button>
      <button type="button" role="tab" aria-selected={activeTab === 'users'}
        className={`live-module-tab${activeTab === 'users' ? ' active' : ''}`}
        onClick={() => setActiveTab('users')}><UsersRound size={15} /> Users {userPage ? `(${userPage.totalElements})` : ''}</button>
      {platformAdmin && <button type="button" role="tab" aria-selected={activeTab === 'approvals'}
        className={`live-module-tab${activeTab === 'approvals' ? ' active' : ''}`}
        onClick={() => setActiveTab('approvals')}><History size={15} /> Privileged approvals {approvalRequests.length ? `(${approvalRequests.length})` : ''}</button>}
      <button type="button" role="tab" aria-selected={activeTab === 'permissions'}
        className={`live-module-tab${activeTab === 'permissions' ? ' active' : ''}`}
        onClick={() => setActiveTab('permissions')}><KeyRound size={15} /> Permission catalogue ({permissions.length})</button>
    </nav>

    {inviteOpen && <Card className="user-invite-card">
      <div className="table-card-head"><div><h4>Invite a user</h4><p>They’ll receive an activation link by email.</p></div>
        <button type="button" className="icon-button" onClick={() => setInviteOpen(false)} aria-label="Close invitation form"><X size={17} /></button></div>
      <form className="identity-fields" onSubmit={(event) => void submitInvite(event)}>
        <p className="settings-footnote">Sensitive roles must be assigned after invitation through the reviewed role-assignment flow.</p>
        <label>First name<input name="firstName" required maxLength={80} placeholder="e.g. Grace" /></label>
        <label>Last name<input name="lastName" required maxLength={80} placeholder="e.g. Namukasa" /></label>
        <label>Institutional email<input name="email" type="email" required maxLength={180} placeholder="e.g. grace.namukasa@institution.edu" /></label>
        <label>Role<select name="roleName" required>{roles.filter((item) => !isSensitiveRole(item)).map((item) =>
          <option key={item.name} value={item.name}>{item.displayName}</option>)}</select></label>
        {inviteError && <p className="scholarship-form-error" role="alert">{inviteError}</p>}
        <div className="settings-actions"><Button type="button" variant="ghost" onClick={() => setInviteOpen(false)}>Cancel</Button>
          <Button type="submit" loading={inviting} disabled={inviting || roles.length === 0}>Send invitation</Button></div>
      </form>
    </Card>}

    {loading ? <Card className="user-invite-card"><ContentSkeleton label="Loading role and permission records" /></Card> : <>
      {activeTab === 'roles' && <div className="users-layout">
        <Card className="roles-card">
          <div className="table-card-head"><div><h4>Role templates</h4><p>{filteredRoles.length} available templates</p></div><ShieldCheck size={19} className="header-icon" /></div>
          <div className="role-list">{sortedRoles.map((item) => <div className="role-list-entry" key={item.name}>
            <button type="button" className={`role-list-item ${item.name === selectedRole?.name ? 'selected' : ''}`}
              onClick={() => setSelectedRoleName(item.name)}>
              <span className="role-avatar" style={{ background: item.systemRole ? '#475569' : '#16856B' }}>
                {item.displayName.split(/\s+/).slice(0, 2).map((part) => part[0]).join('').toUpperCase()}
              </span><span><strong>{item.displayName}</strong><small>{item.description}</small>
                <small>{item.permissionCodes.length} permission grants · {item.systemRole ? 'System role' : 'Institution template'}</small></span>
            </button>
            {!item.systemRole && <Button type="button" size="sm" variant="ghost" aria-label={`Edit ${item.displayName}`}
              onClick={() => openRoleEditor(item)}><Pencil size={14} /></Button>}
            {!item.systemRole && <Button type="button" size="sm" variant="ghost" aria-label={`Delete ${item.displayName}`}
              onClick={() => void deleteRole(item)}><Trash2 size={14} /></Button>}
          </div>)}
          {!filteredRoles.length && <EmptyNotice>No role templates match this search.</EmptyNotice>}</div>
        </Card>

        <Card className="permission-card">
          {selectedRole ? <>
            <div className="table-card-head"><div><div className="eyebrow">{selectedRole.systemRole ? 'System role · read only' : 'Institution role template'}</div>
              <h4>{selectedRole.displayName}</h4><p>{selectedRole.description}</p></div>
              <Badge tone={selectedRole.systemRole ? 'neutral' : 'success'}>{selectedRole.permissionCodes.length} grants</Badge></div>
            <div className="role-comparison-control">
              <label className="live-field role-compare-field"><span>Compare with role</span>
                <select value={comparisonRole?.name ?? ''} onChange={(event) => setComparisonRoleName(event.target.value)}
                  aria-label="Compare permissions with role">
                  <option value="">No comparison</option>
                  {roles.map((item) => <option key={item.name} value={item.name}>{item.displayName}</option>)}
                </select></label>
              <div className="role-compare-summary">
                <Badge tone="info">{permissionOnlyToSelected.length} only on {selectedRole.displayName}</Badge>
                <Badge tone="purple">{permissionOnlyToCompared.length} only on {comparisonRole?.displayName ?? '—'}</Badge>
                {comparisonRole && <Badge tone="neutral">{selectedRole.permissionCodes.length - permissionOnlyToSelected.length} shared grants</Badge>}
              </div>
            </div>
            <div className="permission-grid">{sortedPermissions.map((permission) => {
              const granted = selectedRole.permissionCodes.includes(permission.code)
              const compared = comparisonRole?.permissionCodes.includes(permission.code) ?? false
              return <div className={`permission-row ${granted ? '' : 'permission-row-denied'}`} key={permission.code}>
                <span className={`permission-check ${granted ? '' : 'permission-check-denied'}`}><ShieldCheck size={13} /></span>
                <span className="permission-label"><strong>{permissionLabel(permission)}</strong><small>{permission.code}</small></span>
                <span className={`permission-state ${granted ? '' : 'permission-state-denied'}`}>{granted ? 'Granted' : 'Not granted'}</span>
                <span className="permission-comparison-state">{compared ? 'Compare: yes' : 'Compare: no'}</span>
              </div>
            })}</div>
            {!permissions.length && <EmptyNotice>No permission definitions are available.</EmptyNotice>}
            <div className="permission-note"><ShieldCheck size={16} /><span>System roles are protected. Create an institution role template to apply a least-privilege permission set.</span></div>
            <section className="access-history">
              <h3><History size={15} /> Permission grant / revoke history</h3>
              {historyError && <p role="alert">{historyError}</p>}
              {roleHistory.length ? roleHistory.map((entry, index) => <article key={`${entry.occurredAt}-${index}`}>
                <strong>{entry.action.replace(/_/g, ' ')}</strong><span>{entry.details}</span>
                <small>{entry.actorName} · {dateTime(entry.occurredAt)}</small>
              </article>) : <EmptyNotice>No permission changes have been recorded for this role.</EmptyNotice>}
            </section>
          </> : <EmptyNotice>No role templates are available.</EmptyNotice>}
        </Card>
      </div>}

      {platformAdmin && activeTab === 'approvals' && <><div className="table-filter-row">
<div className="live-form-grid academic-list-filters">
<label className="live-field"><span>Search queue</span><input value={approvalQuery} onChange={(event) => { setApprovalQuery(event.target.value); setApprovalPage(0) }} placeholder="Search account, role, or reason" /></label>
<label className="live-field"><span>Status</span><select value={approvalStatusFilter} onChange={(event) => { setApprovalStatusFilter(event.target.value); setApprovalPage(0) }}><option value="PENDING">Pending</option><option value="APPROVED">Approved</option><option value="REJECTED">Rejected</option><option value="">All requests</option></select></label>
</div>
</div><Card className="user-invite-card">
        <div className="table-card-head"><div><h4>Privileged role approvals</h4>
          <p>Independent review by a Super Administrator is required before privileged roles take effect.</p></div>
          <Badge tone={approvalRequests.length ? 'warning' : 'success'}>
            {approvalsLoading ? 'Loading' : `${approvalRequests.length} matching`}
          </Badge></div>
        {historyError && <p role="alert">{historyError}</p>}
        {approvalsLoading ? <TableSkeleton rows={2} columns={5} label="Loading privileged role approvals" /> :
          approvalRequests.length ? <>
            <div className="role-approval-list">{sortedApprovalRequests.slice(approvalPage * approvalPageSize, approvalPage * approvalPageSize + approvalPageSize).map((request) => {
              const selfReview = request.requestedBy === currentUserId || request.accountId === currentUserId
              const isPending = request.status === 'PENDING'
              return <article className="role-approval-item" key={request.id}>
                <div><strong>{request.accountName}</strong><small>{request.email}</small> <Badge tone={request.status === 'APPROVED' ? 'success' : request.status === 'REJECTED' ? 'danger' : 'warning'}>{request.status}</Badge></div>
                <p><strong>Requested roles:</strong> {request.requestedRoleNames.map((name) =>
                  roles.find((role) => role.name === name)?.displayName ?? name).join(', ')}</p>
                <p><strong>Previous roles:</strong> {request.previousRoleNames.map((name) =>
                  roles.find((role) => role.name === name)?.displayName ?? name).join(', ') || 'No roles'}</p>
                <p><strong>Requested by:</strong> {request.requesterName} · {dateTime(request.requestedAt)}</p>
                <p>{request.reason}</p>
                {request.decisionNote && <p><strong>Decision note:</strong> {request.decisionNote}</p>}
                {isPending && <>
                  <label>Decision note<textarea maxLength={500} required value={approvalNotes[request.id] ?? ''}
                    onChange={(event) => setApprovalNotes((current) => ({ ...current, [request.id]: event.target.value }))} /></label>
                  {selfReview && <p role="note">The requester and target account cannot approve this change.</p>}
                  <div className="settings-actions">
                    <Button type="button" variant="outline" disabled={selfReview || !approvalNotes[request.id]?.trim()}
                      onClick={() => void decideApproval(request, false)}>Reject request</Button>
                    <Button type="button" disabled={selfReview || !approvalNotes[request.id]?.trim()}
                      onClick={() => void decideApproval(request, true)}>Approve privileged roles</Button>
                  </div>
                </>}
              </article>
            })}</div>
            <TablePagination page={approvalPage} pageSize={approvalPageSize} total={approvalRequests.length} pageSizeOptions={[5, 10, 25]} onPageChange={setApprovalPage} onPageSizeChange={(size) => { setApprovalPageSize(size); setApprovalPage(0) }} label="Role approval pages" />
          </> : <EmptyNotice>No privileged role requests match the current filter.</EmptyNotice>}
      </Card></>}

      {activeTab === 'permissions' && <Card className="user-invite-card">
        <div className="table-card-head"><div><h4>Explicit permission catalogue</h4>
          <p>Permission codes are immutable because APIs enforce them; only platform administrators can edit this catalogue.</p></div>
          {platformAdmin && <Button type="button" size="sm" variant="outline" onClick={() => setPermissionEditor(null)}><Plus size={15} /> New permission</Button>}
        </div>
        {permissions.length ? <div className="permission-admin-list">{sortedPermissions.map((permission) =>
          <div className={`permission-admin-row ${permission.code === selectedPermission?.code ? 'selected' : ''}`} key={permission.code}>
            <button type="button" onClick={() => setSelectedPermissionCode(permission.code)}>
              <strong>{permission.code}</strong><span>{permission.description}</span>
            </button>
            {platformAdmin && <div><Button type="button" size="sm" variant="ghost" aria-label={`Edit ${permission.code}`}
              onClick={() => setPermissionEditor(permission)}><Pencil size={14} /></Button>
              <Button type="button" size="sm" variant="ghost" aria-label={`Delete ${permission.code}`}
                onClick={() => void deletePermission(permission)}><Trash2 size={14} /></Button></div>}
          </div>)}</div> : <EmptyNotice>No permissions have been defined.</EmptyNotice>}
        {selectedPermission && <section className="access-history">
          <h3><History size={15} /> {selectedPermission.code} audit history</h3>
          {permissionHistory.length ? permissionHistory.map((entry, index) => <article key={`${entry.occurredAt}-${index}`}>
            <strong>{entry.action}</strong><span>{entry.details}</span><small>{entry.actorName} · {dateTime(entry.occurredAt)}</small>
          </article>) : <EmptyNotice>No catalogue changes have been recorded.</EmptyNotice>}
        </section>}
      </Card>}

      {activeTab === 'users' && <><div className="table-filter-row">
<div className="live-form-grid academic-list-filters">
<label className="live-field"><span>Account status</span><select value={userStatusFilter} onChange={(event) => { setUserStatusFilter(event.target.value as '' | 'active' | 'inactive'); setUserPageNumber(0) }} aria-label="Filter by account status"><option value="">All statuses</option><option value="active">Active</option><option value="inactive">Inactive</option></select></label>
<label className="live-field"><span>Assigned role</span><select value={userRoleFilter} onChange={(event) => { setUserRoleFilter(event.target.value); setUserPageNumber(0) }} aria-label="Filter by assigned role"><option value="">All roles</option>{roles.map((role) => <option key={role.name} value={role.name}>{role.displayName}</option>)}</select></label>
{(userQuery || userStatusFilter || userRoleFilter) && <div className="live-field"><span aria-hidden="true">&nbsp;</span><Button type="button" size="sm" variant="ghost" onClick={() => { setUserQuery(''); setUserStatusFilter(''); setUserRoleFilter(''); setUserPageNumber(0) }}>Clear filters</Button></div>}
</div>
<label className="toolbar-search"><Search size={16} /><input value={userQuery}
            onChange={(event) => { setUserQuery(event.target.value); setUserPageNumber(0) }}
            placeholder="Search accounts" aria-label="Search accounts" /></label>
</div><Card className="user-invite-card">
        <div className="table-card-head"><div><h4>Account role assignments</h4>
          <p>{userPage ? `${userPage.totalElements} matching accounts · ` : ''}Preview the current and proposed access before applying an audited change.</p></div>
          
        </div>
        {usersLoading ? <TableSkeleton rows={5} columns={5} label="Loading accounts" /> :
          userPage?.content.length ? <div className="table-responsive"><table className="data-table">
            <thead><tr><SortableTableHeader label="Account" sortKey="name" activeSortKey={userSort} direction={userSortDirection} onSort={sortUsersBy} /><SortableTableHeader label="Email" sortKey="email" activeSortKey={userSort} direction={userSortDirection} onSort={sortUsersBy} /><SortableTableHeader label="Status" sortKey="status" activeSortKey={userSort} direction={userSortDirection} onSort={sortUsersBy} /><th>Assigned roles</th><th>Action</th></tr></thead>
            <tbody>{userPage.content.map((user) => <tr key={user.id}>
              <td><strong>{user.firstName} {user.lastName}</strong></td><td>{user.email}</td>
              <td><Badge tone={user.active ? 'success' : 'neutral'}>{user.active ? 'Active' : 'Inactive'}</Badge></td>
              <td>{user.roleNames.map((name) => roles.find((item) => item.name === name)?.displayName ?? name).join(', ') || 'No roles'}</td>
              <td><Button type="button" size="sm" variant={user.id === selectedUserId ? 'outline' : 'ghost'}
                onClick={() => setSelectedUserId(user.id)}>{user.id === selectedUserId ? 'Selected' : 'Review access'}</Button></td>
            </tr>)}</tbody>
          </table></div> : <EmptyNotice>No accounts matched this filter.</EmptyNotice>}
        {userPage && userPage.totalElements > 0 && <TablePagination page={userPage.number} pageSize={userPageSize} total={userPage.totalElements} pageSizeOptions={[10, 25, 50, 100]} onPageChange={setUserPageNumber} onPageSizeChange={(size) => { setUserPageSize(size); setUserPageNumber(0) }} label="Account role pages" />}
        {selectedUser && <form className="role-assignment-form" onSubmit={(event) => void saveUserRoles(event)}>
          <div className="table-card-head"><div><h4>Proposed access · {selectedUser.firstName} {selectedUser.lastName}</h4>
            <p>{roleDiff.added.length} role(s) added · {roleDiff.removed.length} role(s) removed</p></div>
            <Badge tone={selectedUser.active ? 'success' : 'neutral'}>{selectedUser.active ? 'Active account' : 'Inactive account'}</Badge></div>
          <div className="role-assignment-grid">{roles.map((item) => <label key={item.name} className="role-assignment-option">
            <input type="checkbox" checked={draftRoles.includes(item.name)}
              disabled={!platformAdmin && !currentUserRoleNames.includes(item.name)
                && (item.name === 'SUPER_ADMINISTRATOR'
                  || item.permissionCodes.some((code) => platformAdminPermissionCodes.has(code)))}
              onChange={(event) => setDraftRoles((current) => event.target.checked
                ? [...current, item.name] : current.filter((name) => name !== item.name))} />
            <span><strong>{item.displayName}</strong><small>{item.description}</small></span>
            {isSensitiveRole(item) && <Badge tone="warning">Sensitive</Badge>}
          </label>)}</div>
          {assignmentConflict && <p className="role-policy-warning" role="alert">
            Separation of duties prevents combining {assignmentConflict[0]} with {assignmentConflict[1]}.
          </p>}
          <div className="role-change-preview"><strong>Before</strong><span>{currentUserRoleNames.map((name) =>
            roles.find((item) => item.name === name)?.displayName ?? name).join(', ') || 'No roles'}</span>
            <strong>After</strong><span>{draftRoles.map((name) => roles.find((item) => item.name === name)?.displayName ?? name)
              .join(', ') || 'No roles'}</span></div>
          {addedSensitiveRoles.map((item) => <label className="sensitive-confirmation" key={item.name}>
            Confirm sensitive assignment by typing <strong>ASSIGN {item.displayName}</strong>
            <input value={sensitiveConfirmations[item.name] ?? ''}
              onChange={(event) => setSensitiveConfirmations((current) => ({ ...current, [item.name]: event.target.value }))}
              autoComplete="off" required />
          </label>)}
          <label className="role-change-reason">Reason for this access change
            <textarea required maxLength={500} value={roleChangeReason}
              onChange={(event) => setRoleChangeReason(event.target.value)} rows={2} placeholder="e.g. Assigned as Head of Department for Computing" />
          </label>
          <div className="settings-actions"><Button type="button" variant="outline"
            onClick={() => { setDraftRoles([...selectedUser.roleNames]); setRoleChangeReason(''); setSensitiveConfirmations({}) }}>Discard preview</Button>
            <Button type="submit" loading={savingRoleAssignment} disabled={savingRoleAssignment
              || (roleDiff.added.length === 0 && roleDiff.removed.length === 0)
              || !roleChangeReason.trim() || Boolean(assignmentConflict) || addedSensitiveRoles.some((item) =>
                sensitiveConfirmations[item.name] !== `ASSIGN ${item.displayName}`)}>
              {addedSensitiveRoles.length ? 'Request privileged role approval' : 'Apply role change'}
            </Button></div>
          <section className="access-history">
            <h3><History size={15} /> Account role audit history</h3>
            {historyError && <p role="alert">{historyError}</p>}
            {userHistory.length ? userHistory.map((entry) => <article key={entry.id}>
              <strong>{entry.previousRoles.map((name) => roles.find((item) => item.name === name)?.displayName ?? name).join(', ') || 'No roles'}
                {' → '}{entry.newRoles.map((name) => roles.find((item) => item.name === name)?.displayName ?? name).join(', ')}</strong>
              <span>{entry.reason}</span><small>{entry.actorName} · {dateTime(entry.changedAt)}</small>
            </article>) : <EmptyNotice>No account role changes have been recorded.</EmptyNotice>}
          </section>
          <section className="access-history">
            <h3><History size={15} /> Privileged role approval history</h3>
            {userApprovalHistory.length ? userApprovalHistory.map((request) => <article key={request.id}>
              <strong>{request.status}: {request.requestedRoleNames.map((name) =>
                roles.find((role) => role.name === name)?.displayName ?? name).join(', ')}</strong>
              <span>{request.reason}</span>
              <small>Requested by {request.requesterName} · {dateTime(request.requestedAt)}
                {request.deciderName ? ` · ${request.status.toLowerCase()} by ${request.deciderName}` : ''}</small>
              {request.decisionNote && <span>Decision: {request.decisionNote}</span>}
            </article>) : <EmptyNotice>No privileged role approvals have been requested for this account.</EmptyNotice>}
          </section>
        </form>}
      </Card></>}
    </>}

    {roleEditor !== false && <Card className="user-invite-card access-editor">
      <div className="table-card-head"><div><h4>{roleEditor ? 'Edit role template' : 'Create role template'}</h4>
        <p>Use the minimum permission set needed for the role.</p></div>
        <button type="button" className="icon-button" onClick={() => setRoleEditor(false)} aria-label="Close role editor"><X size={17} /></button></div>
      <form className="identity-fields" onSubmit={(event) => void saveRoleTemplate(event)}>
        <label>Role name<input required maxLength={50} value={editorName} onChange={(event) => setEditorName(event.target.value)} placeholder="e.g. Academic Advisor" /></label>
        <label>Description<input required maxLength={150} value={editorDescription} onChange={(event) => setEditorDescription(event.target.value)} placeholder="e.g. Advises students and reviews academic progression" /></label>
        <div className="role-editor-permissions"><h3>Permissions ({editorPermissions.length})</h3>
          <p className="settings-footnote">Privileged permissions are reserved for institution-approved system roles. Maker and approver permissions must remain on separate roles.</p>
          {permissions.map((permission) => <label key={permission.code}>
            <input type="checkbox" checked={editorPermissions.includes(permission.code)}
              disabled={(privilegedPermissionCodes.has(permission.code) && !editorPermissions.includes(permission.code))
                || (!platformAdmin && platformAdminPermissionCodes.has(permission.code))}
              onChange={(event) => {
                const checked = event.currentTarget.checked
                setEditorPermissions((current) => checked
                  ? [...current, permission.code] : current.filter((code) => code !== permission.code))
              }} />
            <span><strong>{permission.description}</strong><small>{permission.code}
              {privilegedPermissionCodes.has(permission.code) ? ' · Assigned through privileged-role approval' : ''}
              {!platformAdmin && platformAdminPermissionCodes.has(permission.code) ? ' · Platform administrator only' : ''}</small></span>
          </label>)}</div>
        {roleEditorConflict && <p className="role-policy-warning" role="alert">
          This role cannot combine {roleEditorConflict[0]} with {roleEditorConflict[1]}.
        </p>}
        <div className="settings-actions"><Button type="button" variant="outline" onClick={() => setRoleEditor(false)}>Cancel</Button>
          <Button type="submit" loading={savingEditor} disabled={savingEditor || permissions.length === 0 || Boolean(roleEditorConflict)}>
            {roleEditor ? 'Save template' : 'Create template'}
          </Button></div>
      </form>
    </Card>}

    {permissionEditor !== false && <Card className="user-invite-card access-editor">
      <div className="table-card-head"><div><h4>{permissionEditor ? 'Edit permission description' : 'Create permission'}</h4>
        <p>Permission codes are immutable and must match a server-enforced capability.</p></div>
        <button type="button" className="icon-button" onClick={() => setPermissionEditor(false)} aria-label="Close permission editor"><X size={17} /></button></div>
      <form className="identity-fields" onSubmit={(event) => void savePermission(event)}>
        <label>Permission code<input name="code" required maxLength={100} disabled={Boolean(permissionEditor)}
          defaultValue={permissionEditor ? permissionEditor.code : ''} pattern="[A-Za-z0-9._:-]+" placeholder="e.g. academic:read" /></label>
        <label>Description<input name="description" required maxLength={150}
          defaultValue={permissionEditor ? permissionEditor.description : ''} placeholder="e.g. View academic programmes and units" /></label>
        <div className="settings-actions"><Button type="button" variant="outline" onClick={() => setPermissionEditor(false)}>Cancel</Button>
          <Button type="submit" loading={savingEditor} disabled={savingEditor}>
            {permissionEditor ? 'Save description' : 'Create permission'}
          </Button></div>
      </form>
    </Card>}
  </>
}
