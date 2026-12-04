import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import toast from 'react-hot-toast'
import { admissionsApi, type ApiSecurityAccount, type ApiSecurityEvent, type ApiUserSession } from '../admissions-api'
import { useAppContext } from '../app-context'
import { Badge, Button, Card, TableEmptyRow, TablePagination, TableSkeleton } from './ui'

export function SecurityOperationsPage() {
  const { can } = useAppContext()
  const canRead = can('administration.read')
  const canReadAccounts = can('users.manage') || can('administration.manage')
  const [accounts, setAccounts] = useState<ApiSecurityAccount[]>([])
  const [accountQuery, setAccountQuery] = useState('')
  const [accountPage, setAccountPage] = useState(0)
  const [accountPageSize, setAccountPageSize] = useState(25)
  const [accountTotal, setAccountTotal] = useState(0)
  const [accountsLoading, setAccountsLoading] = useState(true)
  const [accountsError, setAccountsError] = useState('')
  const [selectedAccountId, setSelectedAccountId] = useState<string | null>(null)
  const [accountSessions, setAccountSessions] = useState<ApiUserSession[]>([])
  const [sessionsLoading, setSessionsLoading] = useState(false)
  const [sessionsError, setSessionsError] = useState('')
  const [sessionReason, setSessionReason] = useState('')
  const [events, setEvents] = useState<ApiSecurityEvent[]>([])
  const [eventTotal, setEventTotal] = useState(0)
  const [eventPage, setEventPage] = useState(0)
  const [eventPageSize, setEventPageSize] = useState(25)
  const [eventsLoading, setEventsLoading] = useState(true)
  const [eventsError, setEventsError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    if (!canReadAccounts) return
    let active = true
    setAccountsLoading(true)
    setAccountsError('')
    void admissionsApi.securityAccounts(accountQuery, accountPage, accountPageSize)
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
  }, [accountQuery, accountPage, accountPageSize, reloadKey, canReadAccounts])

  useEffect(() => {
    if (!canRead) return
    let active = true
    setEventsLoading(true)
    setEventsError('')
    void admissionsApi.securityEvents(eventPage, eventPageSize)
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
  }, [reloadKey, eventPage, eventPageSize, canRead])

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
    if (!window.confirm('Revoke every active session for this account?')) return
    try {
      const result = await admissionsApi.revokeAllSecuritySessions(selectedAccountId, sessionReason.trim())
      setReloadKey((key) => key + 1)
      toast.success(`${result.revokedCount} session${result.revokedCount === 1 ? '' : 's'} revoked.`)
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'The account sessions could not be revoked.')
    }
  }

  const selectedAccount = accounts.find((account) => account.id === selectedAccountId)

  return <div className="system-admin-workspace">
    <div className="admissions-page-heading system-admin-heading">
      <div><div className="eyebrow">Platform governance</div><h2>Security & access</h2>
        <p>Review security events and account MFA enrollment without exposing secrets or verification codes.</p></div>
      <Button type="button" variant="outline" onClick={() => setReloadKey((key) => key + 1)}
        disabled={eventsLoading || (canReadAccounts && accountsLoading)}>Refresh</Button>
    </div>

    <Card className="system-admin-panel">
      <div className="card-header"><div><h2>Security events</h2>
        <p>{eventTotal} recorded security event{eventTotal === 1 ? '' : 's'} · new failed sign-ins are captured from this release onward.</p></div></div>
      {eventsError && <p className="system-admin-error" role="alert">{eventsError}</p>}
      {eventsLoading ? <TableSkeleton rows={4} columns={3} label="Loading security events" />
        : <div className="table-responsive"><table className="data-table">
          <thead><tr><th>Time</th><th>Related record</th><th>Event</th></tr></thead>
          <tbody>{events.length ? events.map((event) => <tr key={event.id}>
            <td>{new Date(event.occurredAt).toLocaleString()}</td>
            <td>{event.relatedRecordId ? <code>{event.relatedRecordId}</code> : '—'}</td>
            <td><Badge tone={event.summary === 'LOGIN FAILED' ? 'danger' : 'info'}>{event.summary}</Badge></td>
          </tr>) : <TableEmptyRow colSpan={3} message="No security events recorded."
            description="New authentication and MFA security events will appear here." />}</tbody>
        </table></div>}
      {eventTotal > 0 && <TablePagination page={eventPage} pageSize={eventPageSize} total={eventTotal}
        onPageChange={setEventPage} onPageSizeChange={(size) => { setEventPageSize(size); setEventPage(0) }}
        label="Security event pages" />}
    </Card>

    {canReadAccounts && <Card className="system-admin-panel">
      <div className="card-header"><div><h2>Account MFA enrollment</h2>
        <p>Read-only status for {accountTotal} institution account{accountTotal === 1 ? '' : 's'}.</p></div></div>
      <div className="module-toolbar student-toolbar">
        <label className="toolbar-search"><span className="sr-only">Search accounts</span>
          <input value={accountQuery} onChange={(event) => { setAccountQuery(event.target.value); setAccountPage(0) }}
            placeholder="Search name or email" /></label>
      </div>
      {accountsError && <p className="system-admin-error" role="alert">{accountsError}</p>}
      {accountsLoading ? <TableSkeleton rows={5} columns={4} label="Loading account MFA status" />
        : <div className="table-responsive"><table className="data-table">
          <thead><tr><th>Account</th><th>Roles</th><th>Account status</th><th>MFA methods</th><th>Sessions</th></tr></thead>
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
            </tr>
          }) : <TableEmptyRow colSpan={4} message="No matching accounts."
            description="Try a different name or email search." />}</tbody>
        </table></div>}
      {accountTotal > 0 && <TablePagination page={accountPage} pageSize={accountPageSize} total={accountTotal}
        onPageChange={setAccountPage} onPageSizeChange={(size) => { setAccountPageSize(size); setAccountPage(0) }}
        label="Account security pages" />}
      <div className="system-admin-workload-note" role="note">
        MFA state is read-only here. Account holders manage their own methods in <Link to="/settings/security">Security settings</Link>.
        New sessions are inventoried and can be revoked here; older tokens from before session tracking expire naturally.
      </div>
      {selectedAccountId && <div className="system-admin-session-detail">
        <div className="card-header"><div><h3>Sessions · {selectedAccount ? `${selectedAccount.firstName} ${selectedAccount.lastName}` : selectedAccountId}</h3>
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
            <thead><tr><th>Issued</th><th>Expires</th><th>Status</th><th>Action</th></tr></thead>
            <tbody>{accountSessions.length ? accountSessions.map((session) => {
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
