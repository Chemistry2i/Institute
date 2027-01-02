import { useState, type FormEvent } from 'react'
import toast from 'react-hot-toast'
import { LockKeyhole, ShieldOff } from 'lucide-react'
import { admissionsApi } from '../../admissions-api'
import { Button, Card, ErrorState } from '../shared/ui'

export function ELibraryAccessWorkspace() {
  const [personId, setPersonId] = useState('')
  const [repositoryItemId, setRepositoryItemId] = useState('')
  const [grantType, setGrantType] = useState('PROXY_ACCESS')
  const [expiresAt, setExpiresAt] = useState('')
  const [grantId, setGrantId] = useState('')
  const [grant, setGrant] = useState<Record<string, unknown> | null>(null)
  const [error, setError] = useState('')

  const grantAccess = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setError('')
    try {
      const result = await admissionsApi.grantELibraryAccess({
        personId,
        repositoryItemId: repositoryItemId || undefined,
        grantType,
        expiresAt: expiresAt ? new Date(expiresAt).toISOString() : undefined,
      })
      setGrant(result)
      setGrantId(String(result.id ?? ''))
      toast.success('E-library access grant created')
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'Access grant could not be created')
    }
  }

  const revoke = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setError('')
    try {
      await admissionsApi.revokeELibraryAccess(grantId)
      toast.success('E-library access grant revoked')
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'Access grant could not be revoked')
    }
  }

  return <div className="live-library-shortcuts">
    {error && <ErrorState title="E-library access failed" description={error} />}
    <Card className="live-form-card">
      <form onSubmit={grantAccess}>
        <div className="live-form-heading"><div><strong>Grant repository access</strong><p>Create proxy or institutional access to embargo-controlled repository items.</p></div></div>
        <div className="live-form-grid">
          <label className="live-field"><span>Person ID</span><input value={personId} onChange={(event) => setPersonId(event.target.value)} required /></label>
          <label className="live-field"><span>Repository item ID (optional)</span><input value={repositoryItemId} onChange={(event) => setRepositoryItemId(event.target.value)} /></label>
          <label className="live-field"><span>Grant type</span><select value={grantType} onChange={(event) => setGrantType(event.target.value)}><option value="PROXY_ACCESS">Proxy access</option><option value="SSO_ACCESS">SSO access</option><option value="INSTITUTIONAL_ACCESS">Institutional access</option></select></label>
          <label className="live-field"><span>Expires at</span><input type="datetime-local" value={expiresAt} onChange={(event) => setExpiresAt(event.target.value)} /></label>
        </div>
        <Button type="submit"><LockKeyhole size={14}/>Create access grant</Button>
      </form>
      {grant && <pre className="system-admin-json">{JSON.stringify(grant, null, 2)}</pre>}
    </Card>
    <Card className="live-form-card">
      <form onSubmit={revoke}>
        <div className="live-form-heading"><div><strong>Revoke access</strong><p>Immediately revoke an existing repository access grant.</p></div></div>
        <label className="live-field"><span>Grant ID</span><input value={grantId} onChange={(event) => setGrantId(event.target.value)} required /></label>
        <Button type="submit" variant="outline"><ShieldOff size={14}/>Revoke grant</Button>
      </form>
    </Card>
  </div>
}
