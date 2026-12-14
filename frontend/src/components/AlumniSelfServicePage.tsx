import { useEffect, useState, type FormEvent } from 'react'
import { Award, FileText, HeartHandshake, RefreshCw, Save, UserRound } from 'lucide-react'
import toast from 'react-hot-toast'
import { admissionsApi } from '../admissions-api'
import { Badge, Button, Card, ErrorState, KpiCard, TableEmptyRow, TableSkeleton } from './ui'

export function AlumniSelfServicePage() {
  const [profile, setProfile] = useState<Awaited<ReturnType<typeof admissionsApi.myAlumniProfile>> | null>(null)
  const [donations, setDonations] = useState<Awaited<ReturnType<typeof admissionsApi.myAlumniDonations>>>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [saving, setSaving] = useState(false)
  const [donating, setDonating] = useState(false)
  const [requestingTranscript, setRequestingTranscript] = useState(false)
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    let active = true
    setLoading(true); setError('')
    void Promise.all([
      admissionsApi.myAlumniProfile(),
      admissionsApi.myAlumniDonations().catch(() => []),
    ]).then(([p, d]) => {
      if (!active) return
      setProfile(p); setDonations(d)
    }).catch((err) => {
      if (active) setError(err instanceof Error ? err.message : 'Alumni profile could not be loaded.')
    }).finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [reloadKey])

  const refresh = () => setReloadKey((k) => k + 1)

  const saveProfile = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault()
    const form = new FormData(e.currentTarget)
    setSaving(true)
    try {
      const updated = await admissionsApi.updateMyAlumniProfile({
        employer: String(form.get('employer') || '').trim(),
        jobTitle: String(form.get('jobTitle') || '').trim(),
        email: String(form.get('email') || '').trim(),
        phone: String(form.get('phone') || '').trim(),
        mentorshipOptIn: form.get('mentorshipOptIn') === 'on',
      })
      setProfile(updated)
      toast.success('Alumni profile updated.')
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Could not update alumni profile.')
    } finally { setSaving(false) }
  }

  const submitDonation = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault()
    const formElement = e.currentTarget
    const form = new FormData(formElement)
    setDonating(true)
    try {
      await admissionsApi.createAlumniDonation({
        amount: Number(form.get('amount')),
        currency: String(form.get('currency') || 'UGX').trim().toUpperCase(),
        donationDate: String(form.get('donationDate')),
        purpose: String(form.get('purpose') || '').trim(),
        channel: String(form.get('channel') || 'BANK').trim(),
        reference: String(form.get('reference') || '').trim(),
      })
      toast.success('Donation recorded. Thank you for supporting the institution.')
      formElement.reset()
      refresh()
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Could not record donation.')
    } finally { setDonating(false) }
  }

  const requestTranscript = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault()
    const formElement = e.currentTarget
    const form = new FormData(formElement)
    setRequestingTranscript(true)
    try {
      const res = await admissionsApi.requestAlumniTranscript({
        note: String(form.get('note') || '').trim(),
      })
      toast.success(`Transcript request submitted (${res.status}).`)
      formElement.reset()
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Could not request transcript.')
    } finally { setRequestingTranscript(false) }
  }

  const totalDonated = donations.reduce((sum, d) => sum + d.amount, 0)

  return <div className="module-workspace">
    <div className="admissions-page-actions-only">
      <Button type="button" variant="outline" onClick={refresh}><RefreshCw size={14} /> Refresh</Button>
    </div>
    {error && <ErrorState title="Alumni portal unavailable" description={error} onRetry={refresh} />}
    {loading && <TableSkeleton rows={4} columns={4} label="Loading alumni profile" />}
    {!loading && !error && profile && <>
      <section className="stats-grid module-kpi-strip">
        <KpiCard label="Alumni member" value={profile.fullName} detail={`${profile.studentNumber} · Class of ${profile.graduationYear}`} tone="blue" icon={UserRound} />
        <KpiCard label="Programme" value={profile.programmeName} detail={profile.mentorshipOptIn ? 'Mentorship active' : 'Mentorship opt-out'} tone="teal" icon={Award} />
        <KpiCard label="My donations" value={String(donations.length)} detail={`Total: ${totalDonated.toLocaleString()}`} tone="purple" icon={HeartHandshake} />
      </section>

      <div className="reports-schedule-grid">
        <Card className="live-table-card">
          <div className="table-card-head"><div><h3>Update alumni profile</h3><p>Keep your employment, contact, and mentorship preferences current.</p></div></div>
          <form className="modal-form-grid" onSubmit={(e) => void saveProfile(e)}>
            <label>Employer<input name="employer" defaultValue={profile.employer ?? ''} /></label>
            <label>Job title<input name="jobTitle" defaultValue={profile.jobTitle ?? ''} /></label>
            <label>Email<input name="email" type="email" defaultValue={profile.email ?? ''} /></label>
            <label>Phone<input name="phone" defaultValue={profile.phone ?? ''} /></label>
            <label className="settings-inline-toggle modal-form-wide"><input type="checkbox" name="mentorshipOptIn" defaultChecked={profile.mentorshipOptIn} /> Available to mentor current students</label>
            <div className="modal-form-wide"><Button type="submit" loading={saving}><Save size={14} /> Save profile</Button></div>
          </form>
        </Card>

        <Card className="live-table-card">
          <div className="table-card-head"><div><h3>Request official transcript</h3><p>Submit an alumni transcript or verification request to the Academic Registrar.</p></div></div>
          <form className="modal-form-grid" onSubmit={(e) => void requestTranscript(e)}>
            <label className="modal-form-wide">Purpose / delivery note<textarea name="note" rows={3} required placeholder="e.g. Postgraduate admission or employer verification" /></label>
            <div className="modal-form-wide"><Button type="submit" loading={requestingTranscript}><FileText size={14} /> Submit transcript request</Button></div>
          </form>
        </Card>
      </div>

      <div className="reports-schedule-grid">
        <Card className="live-table-card">
          <div className="table-card-head"><div><h3>Record a donation</h3></div></div>
          <form className="modal-form-grid" onSubmit={(e) => void submitDonation(e)}>
            <label>Amount<input name="amount" type="number" step="0.01" min="1" required /></label>
            <label>Currency<input name="currency" defaultValue="UGX" maxLength={3} required /></label>
            <label>Date<input name="donationDate" type="date" defaultValue={new Date().toISOString().slice(0, 10)} required /></label>
            <label>Channel<select name="channel"><option value="MOBILE_MONEY">Mobile Money</option><option value="BANK">Bank Transfer</option><option value="CARD">Card</option></select></label>
            <label>Purpose<input name="purpose" required placeholder="e.g. Scholarship Fund" /></label>
            <label>Payment reference<input name="reference" required /></label>
            <div className="modal-form-wide"><Button type="submit" loading={donating}><HeartHandshake size={14} /> Record donation</Button></div>
          </form>
        </Card>

        <Card className="live-table-card">
          <div className="table-card-head"><div><h3>My donations ({donations.length})</h3></div></div>
          <div className="table-responsive"><table className="data-table live-data-table">
            <thead><tr><th>Date</th><th>Purpose</th><th>Amount</th><th>Channel</th><th>Reference</th></tr></thead>
            <tbody>{donations.length ? donations.map((d) => <tr key={d.id}>
              <td>{d.donationDate}</td><td><strong>{d.purpose}</strong></td>
              <td>{d.amount.toLocaleString()} {d.currency}</td>
              <td><Badge tone="info">{d.channel}</Badge></td>
              <td className="reference-code">{d.reference}</td>
            </tr>) : <TableEmptyRow colSpan={5} message="No donations recorded yet." />}</tbody>
          </table></div>
        </Card>
      </div>
    </>}
  </div>
}
