import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import toast from 'react-hot-toast'
import { confirmAction } from '../../lib/alerts'
import { maskDatabaseId } from '../../lib/formatters'
import {
  admissionsApi,
  type ApiCurrentUser,
  type ApiMfaRecoveryRequest,
  type ApiSecurityAccount,
  type ApiSecurityEvent,
  type ApiUserSession,
} from '../../admissions-api'
import { useAppContext } from '../../app-context'
import { Badge, Button, Card, SortableTableHeader, sortTableRows, TableEmptyRow, TablePagination, TableSkeleton, ToolbarSearch, type TableSortDirection } from '../shared/ui'

export function SecurityOperationsPage() {
  const { can } = useAppContext()
  const canRead = can('administration.read')
  const canReadAccounts = can('users.manage') || can('administration.manage')
  const canManage = can('administration.manage')
  const [accounts, setAccounts] = useState<ApiSecurityAccount[]>([])
  const [accountQuery, setAccountQuery] = useState('')
  const [accountPage, setAccountPage] = useState(0)
  const [accountPageSize, setAccountPageSize] = useState(25)
  const [accountSort, setAccountSort] = useState<'name'|'email'|'status'>('name')
  const [accountSortDirection, setAccountSortDirection] = useState<TableSortDirection>('ascending')
  const [accountTotal, setAccountTotal] = useState(0)
  const [accountsLoading, setAccountsLoading] = useState(true)
  const [accountsError, setAccountsError] = useState('')
  const [selectedAccountId, setSelectedAccountId] = useState<string | null>(null)
  const [accountSessions, setAccountSessions] = useState<ApiUserSession[]>([])
  const [sessionSortKey, setSessionSortKey] = useState<'issuedAt' | 'expiresAt' | 'status'>('issuedAt')
  const [sessionSortDirection, setSessionSortDirection] = useState<TableSortDirection>('descending')
  const [sessionsLoading, setSessionsLoading] = useState(false)
  const [sessionsError, setSessionsError] = useState('')
  const [sessionReason, setSessionReason] = useState('')
  const [mfaRecoveryTargetId, setMfaRecoveryTargetId] = useState<string | null>(null)
  const [mfaRecoveryReason, setMfaRecoveryReason] = useState('')
  const [mfaRecoveryRequests, setMfaRecoveryRequests] = useState<ApiMfaRecoveryRequest[]>([])
  const [mfaSortKey, setMfaSortKey] = useState<'account' | 'requestedAt' | 'status'>('requestedAt')
  const [mfaSortDirection, setMfaSortDirection] = useState<TableSortDirection>('descending')
  const [mfaDecisionReason, setMfaDecisionReason] = useState('')
  const [currentUser, setCurrentUser] = useState<ApiCurrentUser | null>(null)
  const [events, setEvents] = useState<ApiSecurityEvent[]>([])
  const [eventTotal, setEventTotal] = useState(0)
  const [eventPage, setEventPage] = useState(0)
  const [eventPageSize, setEventPageSize] = useState(25)
  const [eventSort, setEventSort] = useState<'time'|'event'>('time')
  const [eventSortDirection, setEventSortDirection] = useState<TableSortDirection>('descending')
  const [eventFrom, setEventFrom] = useState('')
  const [eventTo, setEventTo] = useState('')
  const [eventType, setEventType] = useState('')
  const [eventOutcome, setEventOutcome] = useState('')
  const [eventAccountQuery, setEventAccountQuery] = useState('')
  const [eventsLoading, setEventsLoading] = useState(true)
  const [eventsError, setEventsError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    if (!canReadAccounts) return
    let active = true
    setAccountsLoading(true)
    setAccountsError('')
    void admissionsApi.securityAccounts(accountQuery, accountPage, accountPageSize, accountSort, accountSortDirection === 'ascending' ? 'asc' : 'desc')
      .then((result) => {
        if (!active) return
        setAccounts(result.content)
        setAccountTotal(result.totalElements)
      })
      .catch((error: unknown) => {
        if (!active) return
        const message = error instanceof Error ? error.message : 'Account security status could not be loaded.'
        setAccountsError(message)
        toast.error(message)
      })
      .finally(() => { if (active) setAccountsLoading(false) })
    return () => { active = false }
  }, [accountQuery, accountPage, accountPageSize, accountSort, accountSortDirection, reloadKey, canReadAccounts])

  useEffect(() => {
    if (!canRead) return
    let active = true
    setEventsLoading(true)
    setEventsError('')
    void admissionsApi.securityEvents(eventPage, eventPageSize, {
      from: eventFrom || undefined,
      to: eventTo || undefined,
      eventType: eventType || undefined,
      outcome: eventOutcome || undefined,
      accountQuery: eventAccountQuery || undefined,
    }, eventSort, eventSortDirection === 'ascending' ? 'asc' : 'desc')
      .then((result) => {
        if (!active) return
        setEvents(result.content)
        setEventTotal(result.totalElements)
      })
      .catch((error: unknown) => {
        if (!active) return
        const message = error instanceof Error ? error.message : 'Security events could not be loaded.'
        setEventsError(message)
        toast.error(message)
      })
      .finally(() => { if (active) setEventsLoading(false) })
    return () => { active = false }
  }, [reloadKey, eventPage, eventPageSize, eventFrom, eventTo, eventType, eventOutcome, eventAccountQuery, eventSort, eventSortDirection, canRead])

  const sortAccountsBy = (key: string) => {
    if (key === accountSort) setAccountSortDirection((current) => current === 'ascending' ? 'descending' : 'ascending')
    else { setAccountSort(key as typeof accountSort); setAccountSortDirection('ascending') }
    setAccountPage(0)
  }
  const sortEventsBy = (key: string) => {
    if (key === eventSort) setEventSortDirection((current) => current === 'ascending' ? 'descending' : 'ascending')
    else { setEventSort(key as typeof eventSort); setEventSortDirection(key === 'time' ? 'descending' : 'ascending') }
    setEventPage(0)
  }
  const sortSessionsBy = (key: string) => {
    if (key === sessionSortKey) setSessionSortDirection((current) => current === 'ascending' ? 'descending' : 'ascending')
    else { setSessionSortKey(key as typeof sessionSortKey); setSessionSortDirection('ascending') }
  }
  const sortMfaRequestsBy = (key: string) => {
    if (key === mfaSortKey) setMfaSortDirection((current) => current === 'ascending' ? 'descending' : 'ascending')
    else { setMfaSortKey(key as typeof mfaSortKey); setMfaSortDirection(key === 'requestedAt' ? 'descending' : 'ascending') }
  }

  useEffect(() => {
    if (!canManage) return
    let active = true
    void Promise.all([admissionsApi.mfaRecoveryRequests(), admissionsApi.currentUser()])
      .then(([requests, user]) => {
        if (!active) return
        setMfaRecoveryRequests(requests)
        setCurrentUser(user)
      })
      .catch((error: unknown) => {
        if (active) toast.error(error instanceof Error ? error.message : 'MFA recovery requests could not be loaded.')
      })
    return () => { active = false }
  }, [reloadKey, canManage])

  useEffect(() => {
    if (!selectedAccountId) {
      setAccountSessions([])
      setSessionsError('')
      return
    }
    let active = true
    setSessionsLoading(true)
    setSessionsError('')
    void admissionsApi.securitySessions(selectedAccountId)
      .then((result) => { if (active) setAccountSessions(result) })
      .catch((error: unknown) => {
        if (!active) return
        const message = error instanceof Error ? error.message : 'Account sessions could not be loaded.'
        setSessionsError(message)
        toast.error(message)
      })
      .finally(() => { if (active) setSessionsLoading(false) })
    return () => { active = false }
  }, [selectedAccountId, reloadKey])

  if (!canRead) {
    return <Card className="permission-empty" role="alert"><h2>Permission required</h2>
      <p>Your role does not have access to account security information.</p></Card>
  }

  const revokeSession = async (session: ApiUserSession) => {
    if (!selectedAccountId || !sessionReason.trim()) {
      toast.error('Enter a reason before revoking a session.')
      return
    }
    try {
      const revoked = await admissionsApi.revokeSecuritySession(selectedAccountId, session.id, sessionReason.trim())
      setAccountSessions((current) => current.map((item) => item.id === revoked.id ? revoked : item))
      setReloadKey((key) => key + 1)
      toast.success('Session revoked.')
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'The session could not be revoked.')
    }
  }

  const revokeAllSessions = async () => {
    if (!selectedAccountId || !sessionReason.trim()) {
      toast.error('Enter a reason before revoking sessions.')
      return
    }
    const ok = await confirmAction({
      title: 'Revoke all active sessions?',
      text: 'Every active session for this account will be terminated immediately.',
      confirmText: 'Revoke sessions',
      tone: 'danger',
    })
    if (!ok) return
    try {
      const result = await admissionsApi.revokeAllSecuritySessions(selectedAccountId, sessionReason.trim())
      setReloadKey((key) => key + 1)
      toast.success(`${result.revokedCount} session${result.revokedCount === 1 ? '' : 's'} revoked.`)
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'The account sessions could not be revoked.')
    }
  }

  const requestMfaRecovery = async () => {
    if (!mfaRecoveryTargetId || !mfaRecoveryReason.trim()) {
      toast.error('Enter a reason before requesting MFA recovery.')
      return
    }
    const ok = await confirmAction({
      title: 'Request MFA recovery review?',
      text: 'Request an independent administrator review to reset MFA and revoke all active sessions for this account.',
      confirmText: 'Request review',
      tone: 'warning',
    })
    if (!ok) return
    try {
      await admissionsApi.requestMfaRecovery(mfaRecoveryTargetId, mfaRecoveryReason.trim())
      setMfaRecoveryReason('')
      setMfaRecoveryTargetId(null)
      setReloadKey((key) => key + 1)
      toast.success('Independent MFA recovery review requested.')
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'MFA recovery could not be requested.')
    }
  }

  const decideMfaRecovery = async (item: ApiMfaRecoveryRequest, approved: boolean) => {
    if (!mfaDecisionReason.trim()) {
      toast.error('Enter a reason for the MFA recovery decision.')
      return
    }
    if (approved) {
      const ok = await confirmAction({
        title: 'Reset MFA and revoke sessions?',
        text: "This will reset the account's MFA methods and revoke every active session.",
        confirmText: 'Approve reset',
        tone: 'danger',
      })
      if (!ok) return
    }
    try {
      await admissionsApi.decideMfaRecoveryRequest(item.id, approved, mfaDecisionReason.trim())
      setMfaDecisionReason('')
      setReloadKey((key) => key + 1)
      toast.success(approved ? 'MFA reset; active sessions were revoked.' : 'MFA recovery request rejected.')
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'MFA recovery decision could not be saved.')
    }
  }

  const selectedAccount = accounts.find((account) => account.id === selectedAccountId)
  const mfaRecoveryTarget = accounts.find((account) => account.id === mfaRecoveryTargetId)

  return <div className="system-admin-workspace">
    <div className="system-admin-actions-only">
      <Button type="button" variant="outline" onClick={() => setReloadKey((key) => key + 1)}
        disabled={eventsLoading || (canReadAccounts && accountsLoading)}>Refresh</Button>
    </div>

    <div className="table-filter-row">
<div className="live-form-grid academic-list-filters">
<label className="live-field"><span>From</span><input type="date" value={eventFrom} onChange={(event) => { setEventFrom(event.target.value); setEventPage(0) }} aria-label="Filter security events from date" /></label>
<label className="live-field"><span>To</span><input type="date" value={eventTo} onChange={(event) => { setEventTo(event.target.value); setEventPage(0) }} aria-label="Filter security events to date" /></label>
<label className="live-field"><span>Event type</span><select value={eventType} onChange={(event) => { setEventType(event.target.value); setEventPage(0) }} aria-label="Filter by event type"><option value="">All types</option><option value="LOGIN">Login succeeded</option><option value="LOGIN_FAILED">Login failed</option><option value="MFA_CHALLENGE">MFA challenge</option><option value="MFA_TOTP_ENABLE">TOTP MFA enabled</option><option value="MFA_TOTP_DISABLE">TOTP MFA disabled</option><option value="MFA_EMAIL_ENABLE">Email MFA enabled</option><option value="MFA_EMAIL_DISABLE">Email MFA disabled</option><option value="MFA_RECOVERY_REQUESTED">MFA recovery requested</option><option value="MFA_RECOVERY_APPROVED">MFA recovery approved</option><option value="MFA_RECOVERY_REJECTED">MFA recovery rejected</option><option value="REQUEST_PRIVILEGED_ROLE_ASSIGNMENT">Role approval requested</option><option value="APPROVE_PRIVILEGED_ROLE_ASSIGNMENT">Role approval granted</option><option value="REJECT_PRIVILEGED_ROLE_ASSIGNMENT">Role approval rejected</option><option value="CONFIGURATION_BASELINE_REQUESTED">Baseline change requested</option><option value="CONFIGURATION_BASELINE_APPROVED">Baseline change approved</option><option value="CONFIGURATION_BASELINE_REJECTED">Baseline change rejected</option></select></label>
<label className="live-field"><span>Outcome</span><select value={eventOutcome} onChange={(event) => { setEventOutcome(event.target.value); setEventPage(0) }} aria-label="Filter by outcome"><option value="">All outcomes</option><option value="SUCCESS">Success / approved</option><option value="FAILURE">Failure / rejected</option><option value="REQUESTED">Requested / challenged</option></select></label>
<label className="live-field"><span>Account</span><input value={eventAccountQuery} onChange={(event) => { setEventAccountQuery(event.target.value); setEventPage(0) }} placeholder="Name, email, or record ID" aria-label="Filter by account" /></label>
{(eventFrom || eventTo || eventType || eventOutcome || eventAccountQuery) && <div className="live-field"><span aria-hidden="true">&nbsp;</span><Button type="button" size="sm" variant="ghost" onClick={() => { setEventFrom(''); setEventTo(''); setEventType(''); setEventOutcome(''); setEventAccountQuery(''); setEventPage(0) }}>Clear filters</Button></div>}
</div>
</div>
<Card className="system-admin-panel">
      <div className="card-header"><div><h2>Security events</h2>
        <p>{eventTotal} matching security event{eventTotal === 1 ? '' : 's'} · filter by time window, event type, outcome, or account.</p></div></div>
      {eventsError && <p className="system-admin-error" role="alert">{eventsError}</p>}
      {eventsLoading ? <TableSkeleton rows={4} columns={5} label="Loading security events" />
        : <div className="table-responsive"><table className="data-table">
          <thead><tr><SortableTableHeader label="Time" sortKey="time" activeSortKey={eventSort} direction={eventSortDirection} onSort={sortEventsBy} /><th>Account</th><SortableTableHeader label="Event" sortKey="event" activeSortKey={eventSort} direction={eventSortDirection} onSort={sortEventsBy} /><th>Outcome</th><th>Related record</th></tr></thead>
          <tbody>{events.length ? events.map((event) => <tr key={event.id}>
            <td>{new Date(event.occurredAt).toLocaleString()}</td>
            <td>{event.accountLabel ?? '—'}</td>
            <td><strong>{event.summary}</strong>{event.details ? <small>{event.details}</small> : null}</td>
            <td><Badge tone={event.outcome === 'FAILURE' || event.summary === 'LOGIN FAILED' ? 'danger' : event.outcome === 'REQUESTED' ? 'warning' : 'success'}>{event.outcome ?? 'INFO'}</Badge></td>
            <td>{event.relatedRecordId ? <code>{maskDatabaseId(event.relatedRecordId)}</code> : '—'}</td>
          </tr>) : <TableEmptyRow colSpan={5} message="No security events match these filters."
            description="Adjust the time window, type, outcome, or account filter." />}</tbody>
        </table></div>}
      {eventTotal > 0 && <TablePagination page={eventPage} pageSize={eventPageSize} total={eventTotal} pageSizeOptions={[10, 25, 50, 100]}
        onPageChange={setEventPage} onPageSizeChange={(size) => { setEventPageSize(size); setEventPage(0) }}
        label="Security event pages" />}
    </Card>

    {canReadAccounts && <Card className="system-admin-panel">
      <div className="card-header"><div><h2>Account MFA enrollment</h2>
        <p>Read-only status for {accountTotal} institution account{accountTotal === 1 ? '' : 's'}.</p></div></div>
      <div className="module-toolbar student-toolbar">
        <ToolbarSearch value={accountQuery} onChange={(value) => { setAccountQuery(value); setAccountPage(0) }} placeholder="Search name or email" ariaLabel="Search accounts" />
      </div>
      {accountsError && <p className="system-admin-error" role="alert">{accountsError}</p>}
      {accountsLoading ? <TableSkeleton rows={5} columns={4} label="Loading account MFA status" />
        : <div className="table-responsive"><table className="data-table">
          <thead><tr><SortableTableHeader label="Account" sortKey="name" activeSortKey={accountSort} direction={accountSortDirection} onSort={sortAccountsBy} /><th>Roles</th><SortableTableHeader label="Account status" sortKey="status" activeSortKey={accountSort} direction={accountSortDirection} onSort={sortAccountsBy} /><th>MFA methods</th><th>Sessions</th>{canManage && <th>Recovery</th>}</tr></thead>
          <tbody>{accounts.length ? accounts.map((account) => {
            const methods = [
              account.emailMfaEnabled ? 'Email' : '',
              account.totpMfaEnabled ? 'Authenticator' : '',
            ].filter(Boolean)
            return <tr key={account.id}>
              <td><strong>{account.firstName} {account.lastName}</strong><small>{account.email}</small></td>
              <td>{account.roleNames.join(', ')}</td>
              <td><Badge tone={account.active ? 'success' : 'neutral'}>{account.active ? 'Active' : 'Inactive'}</Badge>
                {!account.emailVerified && <small>Email not verified</small>}</td>
              <td>{methods.length ? methods.join(' · ') : <Badge tone="warning">Not enrolled</Badge>}</td>
              <td><div className="system-admin-table-actions"><span>{account.activeSessions} active</span>
                <Button type="button" size="sm" variant="outline"
                  onClick={() => setSelectedAccountId((current) => current === account.id ? null : account.id)}>
                  {selectedAccountId === account.id ? 'Hide' : 'View'}
                </Button></div></td>
              {canManage && <td><Button type="button" size="sm" variant="outline"
                disabled={(!account.emailMfaEnabled && !account.totpMfaEnabled) || account.id === currentUser?.id}
                onClick={() => setMfaRecoveryTargetId((current) => current === account.id ? null : account.id)}>
                {mfaRecoveryTargetId === account.id ? 'Close' : 'Request reset'}
              </Button></td>}
            </tr>
          }) : <TableEmptyRow colSpan={canManage ? 6 : 5} message="No matching accounts."
            description="Try a different name or email search." />}</tbody>
        </table></div>}
      {accountTotal > 0 && <TablePagination page={accountPage} pageSize={accountPageSize} total={accountTotal}
        onPageChange={setAccountPage} onPageSizeChange={(size) => { setAccountPageSize(size); setAccountPage(0) }}
        label="Account security pages" />}
      <div className="system-admin-workload-note" role="note">
        MFA state is read-only here. Account holders manage their own methods in <Link to="/settings/security">Security settings</Link>.
        New sessions are inventoried and can be revoked here; older tokens from before session tracking expire naturally.
        MFA recovery requires a second administrator and revokes the target account's active sessions.
      </div>
      {mfaRecoveryTarget && <div className="system-admin-session-detail">
        <div className="card-header"><div><h3>Request MFA recovery</h3>
          <p>{mfaRecoveryTarget.firstName} {mfaRecoveryTarget.lastName} · {mfaRecoveryTarget.email}</p></div></div>
        <label className="system-admin-session-reason">Recovery reason
          <input value={mfaRecoveryReason} maxLength={500} onChange={(event) => setMfaRecoveryReason(event.target.value)}
            placeholder="Required for independent review and audit history" />
        </label>
        <Button type="button" variant="danger" disabled={!mfaRecoveryReason.trim()} onClick={() => void requestMfaRecovery()}>
          Submit MFA recovery request
        </Button>
      </div>}
      {canManage && <div className="system-admin-session-detail">
        <div className="card-header"><div><h3>Administrator MFA recovery approvals</h3>
          <p>Approval disables configured MFA methods and revokes all active sessions for the target.</p></div></div>
        <label className="system-admin-session-reason">Decision reason
          <input value={mfaDecisionReason} maxLength={500} onChange={(event) => setMfaDecisionReason(event.target.value)}
            placeholder="Required to approve or reject" />
        </label>
        {mfaRecoveryRequests.length ? <div className="table-responsive"><table className="data-table">
          <thead><tr>
            <SortableTableHeader label="Target account" sortKey="account" activeSortKey={mfaSortKey} direction={mfaSortDirection} onSort={sortMfaRequestsBy} />
            <SortableTableHeader label="Request" sortKey="requestedAt" activeSortKey={mfaSortKey} direction={mfaSortDirection} onSort={sortMfaRequestsBy} />
            <SortableTableHeader label="Status" sortKey="status" activeSortKey={mfaSortKey} direction={mfaSortDirection} onSort={sortMfaRequestsBy} />
            <th>Decision</th>
          </tr></thead>
          <tbody>{sortTableRows(mfaRecoveryRequests, (item) => {
            const target = accounts.find((account) => account.id === item.targetAccountId)
            if (mfaSortKey === 'account') return target ? `${target.firstName} ${target.lastName}` : item.targetAccountId
            return mfaSortKey === 'requestedAt' ? item.requestedAt : item.status
          }, mfaSortDirection).map((item) => {
            const target = accounts.find((account) => account.id === item.targetAccountId)
            const canDecide = item.status === 'PENDING' && currentUser?.id !== item.requestedBy
            return <tr key={item.id}>
              <td><strong>{target ? `${target.firstName} ${target.lastName}` : maskDatabaseId(item.targetAccountId)}</strong>
                {target && <small>{target.email}</small>}</td>
              <td>{item.reason}<small>Requested {new Date(item.requestedAt).toLocaleString()} by {maskDatabaseId(item.requestedBy)}</small>
                {item.decisionReason && <small>Decision: {item.decisionReason}</small>}</td>
              <td><Badge tone={item.status === 'APPROVED' ? 'success' : item.status === 'REJECTED' ? 'danger' : 'warning'}>{item.status}</Badge></td>
              <td>{canDecide
                ? <div className="system-admin-table-actions">
                  <Button type="button" size="sm" variant="danger" disabled={!mfaDecisionReason.trim()}
                    onClick={() => void decideMfaRecovery(item, true)}>Approve reset</Button>
                  <Button type="button" size="sm" variant="outline" disabled={!mfaDecisionReason.trim()}
                    onClick={() => void decideMfaRecovery(item, false)}>Reject</Button>
                </div>
                : item.status === 'PENDING' ? <span className="system-admin-muted">Awaiting another administrator</span> : '—'}</td>
            </tr>
          })}</tbody>
        </table></div> : <p className="system-admin-muted">No MFA recovery requests are pending or recorded.</p>}
      </div>}
      {selectedAccountId && <div className="system-admin-session-detail">
        <div className="card-header"><div><h3>Sessions · {selectedAccount ? `${selectedAccount.firstName} ${selectedAccount.lastName}` : maskDatabaseId(selectedAccountId)}</h3>
          <p>Session list is limited to the latest 50 records for this account.</p></div>
          <Button type="button" size="sm" variant="outline" disabled={!selectedAccount?.activeSessions}
            onClick={() => void revokeAllSessions()}>Revoke all active</Button></div>
        <label className="system-admin-session-reason">Reason for revocation
          <input value={sessionReason} maxLength={500} onChange={(event) => setSessionReason(event.target.value)}
            placeholder="Required for audit history" />
        </label>
        {sessionsError && <p className="system-admin-error" role="alert">{sessionsError}</p>}
        {sessionsLoading ? <TableSkeleton rows={3} columns={4} label="Loading account sessions" />
          : <div className="table-responsive"><table className="data-table">
            <thead><tr>
              <SortableTableHeader label="Issued" sortKey="issuedAt" activeSortKey={sessionSortKey} direction={sessionSortDirection} onSort={sortSessionsBy} />
              <SortableTableHeader label="Expires" sortKey="expiresAt" activeSortKey={sessionSortKey} direction={sessionSortDirection} onSort={sortSessionsBy} />
              <SortableTableHeader label="Status" sortKey="status" activeSortKey={sessionSortKey} direction={sessionSortDirection} onSort={sortSessionsBy} />
              <th>Action</th>
            </tr></thead>
            <tbody>{accountSessions.length ? sortTableRows(accountSessions, (session) => {
              if (sessionSortKey === 'status') {
                const active = !session.revokedAt && new Date(session.expiresAt).getTime() > Date.now()
                return active ? 'Active' : session.revokedAt ? 'Revoked' : 'Expired'
              }
              return session[sessionSortKey]
            }, sessionSortDirection).map((session) => {
              const isActive = !session.revokedAt && new Date(session.expiresAt).getTime() > Date.now()
              return <tr key={session.id}>
                <td>{new Date(session.issuedAt).toLocaleString()}</td>
                <td>{new Date(session.expiresAt).toLocaleString()}</td>
                <td><Badge tone={isActive ? 'success' : 'neutral'}>{isActive ? 'Active' : session.revokedAt ? 'Revoked' : 'Expired'}</Badge>
                  {session.revokeReason && <small>{session.revokeReason}</small>}</td>
                <td><Button type="button" size="sm" variant="outline" disabled={!isActive || !sessionReason.trim()}
                  onClick={() => void revokeSession(session)}>Revoke</Button></td>
              </tr>
            }) : <TableEmptyRow colSpan={4} message="No sessions recorded."
              description="Sessions created after session tracking was enabled will appear here." />}</tbody>
          </table></div>}
      </div>}
    </Card>}
  </div>
}
