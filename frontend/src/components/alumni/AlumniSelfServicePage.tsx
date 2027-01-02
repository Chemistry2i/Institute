import { useEffect, useState, type FormEvent } from 'react'
import { Award, Briefcase, FileText, HeartHandshake, Mail, RefreshCw, Save, UserRound, Users } from 'lucide-react'
import toast from 'react-hot-toast'
import { admissionsApi } from '../../admissions-api'
import { Badge, Button, Card, ErrorState, KpiCard, TableEmptyRow, TableSkeleton } from '../shared/ui'
import { PhoneNumberInput } from '../shared/PhoneNumberInput'

type AlumniTab = 'profile' | 'career' | 'donations' | 'mentors'

export function AlumniSelfServicePage() {
  const [tab, setTab] = useState<AlumniTab>('profile')
  const [profile, setProfile] = useState<Awaited<ReturnType<typeof admissionsApi.myAlumniProfile>> | null>(null)
  const [donations, setDonations] = useState<Awaited<ReturnType<typeof admissionsApi.myAlumniDonations>>>([])
  const [careerOutcomes, setCareerOutcomes] = useState<Awaited<ReturnType<typeof admissionsApi.myAlumniCareerOutcomes>>>([])
  const [mentors, setMentors] = useState<Awaited<ReturnType<typeof admissionsApi.availableMentors>>>([])
  const [recordingOutcome, setRecordingOutcome] = useState(false)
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
      admissionsApi.myAlumniCareerOutcomes().catch(() => []),
      admissionsApi.availableMentors().catch(() => []),
    ]).then(([p, d, c, m]) => {
      if (!active) return
      setProfile(p); setDonations(d); setCareerOutcomes(c); setMentors(m)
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

  const submitCareerOutcome = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault()
    const formElement = e.currentTarget
    const form = new FormData(formElement)
    const optional = (name: string) => String(form.get(name) || '').trim() || undefined
    setRecordingOutcome(true)
    try {
      await admissionsApi.recordAlumniCareerOutcome({
        employmentStatus: String(form.get('employmentStatus')),
        employerName: optional('employerName'),
        jobTitle: optional('jobTitle'),
        industry: optional('industry'),
        salaryBand: optional('salaryBand'),
        furtherStudyInstitution: optional('furtherStudyInstitution'),
        notes: optional('notes'),
      })
      toast.success('Career outcome recorded. Thank you for keeping us updated.')
      formElement.reset()
      refresh()
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Could not record career outcome.')
    } finally { setRecordingOutcome(false) }
  }

  const totalDonated = donations.reduce((sum, d) => sum + d.amount, 0)

  const tabs: Array<{ key: AlumniTab; label: string; count?: number }> = [
    { key: 'profile', label: 'Profile & Transcript' },
    { key: 'career', label: 'Career Outcomes', count: careerOutcomes.length },
    { key: 'donations', label: 'Giving & Donations', count: donations.length },
    { key: 'mentors', label: 'Mentor Directory', count: mentors.length },
  ]

  return (
    <div className="module-workspace">
      {error && <ErrorState title="Alumni portal unavailable" description={error} onRetry={refresh} />}
      {loading && <TableSkeleton rows={4} columns={4} label="Loading alumni profile" />}

      {!loading && !error && profile && (
        <>
          <Card style={{ padding: '20px 24px', display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 16, flexWrap: 'wrap' }}>
            <div style={{ display: 'flex', flexDirection: 'column', gap: 4 }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: 10, flexWrap: 'wrap' }}>
                <h2 style={{ margin: 0, fontSize: 20 }}>{profile.fullName}</h2>
                <Badge tone="success">Class of {profile.graduationYear}</Badge>
                <Badge tone={profile.mentorshipOptIn ? 'info' : 'neutral'}>
                  {profile.mentorshipOptIn ? 'Mentor' : 'Member'}
                </Badge>
              </div>
              <span style={{ fontSize: 13, color: 'var(--text-muted, #64748b)' }}>
                {profile.studentNumber} · {profile.programmeName}
                {profile.email ? ` · ${profile.email}` : ''}
              </span>
            </div>
            <Button type="button" variant="outline" size="sm" onClick={refresh}>
              <RefreshCw size={14} /> Refresh
            </Button>
          </Card>

          <section className="stats-grid module-kpi-strip">
            <KpiCard
              label="Graduation cohort"
              value={`${profile.graduationYear}`}
              detail={profile.studentNumber}
              tone="blue"
              icon={Award}
            />
            <KpiCard
              label="Career updates"
              value={String(careerOutcomes.length)}
              detail={profile.jobTitle ? profile.jobTitle : 'Add your current role'}
              tone="teal"
              icon={Briefcase}
            />
            <KpiCard
              label="Total donated"
              value={totalDonated > 0 ? totalDonated.toLocaleString() : '0'}
              detail={`${donations.length} recorded gift${donations.length === 1 ? '' : 's'}`}
              tone="purple"
              icon={HeartHandshake}
            />
            <KpiCard
              label="Available mentors"
              value={String(mentors.length)}
              detail={profile.mentorshipOptIn ? 'You are listed as a mentor' : 'Opt in under Profile'}
              tone="amber"
              icon={Users}
            />
          </section>

          <div
            role="tablist"
            aria-label="Alumni portal sections"
            style={{ display: 'flex', gap: 8, flexWrap: 'wrap', borderBottom: '1px solid var(--border)', paddingBottom: 12 }}
          >
            {tabs.map((item) => (
              <Button
                key={item.key}
                type="button"
                size="sm"
                role="tab"
                aria-selected={tab === item.key}
                variant={tab === item.key ? 'primary' : 'outline'}
                onClick={() => setTab(item.key)}
              >
                {item.label}
                {typeof item.count === 'number' && item.count > 0 ? ` (${item.count})` : ''}
              </Button>
            ))}
          </div>

          {tab === 'profile' && (
            <div className="reports-schedule-grid">
              <Card className="live-table-card">
                <div className="table-card-head">
                  <div style={{ display: 'flex', gap: 10, alignItems: 'center' }}>
                    <UserRound size={18} />
                    <div>
                      <h4 style={{ margin: 0 }}>Alumni profile</h4>
                      <p style={{ margin: 0 }}>Keep your employment, contact, and mentorship preferences current.</p>
                    </div>
                  </div>
                </div>
                <form className="modal-form-grid" onSubmit={(e) => void saveProfile(e)}>
                  <label>Employer<input name="employer" defaultValue={profile.employer ?? ''} /></label>
                  <label>Job title<input name="jobTitle" defaultValue={profile.jobTitle ?? ''} /></label>
                  <label>Email<input name="email" type="email" defaultValue={profile.email ?? ''} /></label>
                  <label>Phone<PhoneNumberInput name="phone" defaultValue={profile.phone ?? ''} /></label>
                  <label className="settings-inline-toggle modal-form-wide">
                    <input type="checkbox" name="mentorshipOptIn" defaultChecked={profile.mentorshipOptIn} />
                    Available to mentor current students
                  </label>
                  <div className="modal-form-wide">
                    <Button type="submit" loading={saving}><Save size={14} /> Save profile</Button>
                  </div>
                </form>
              </Card>

              <Card className="live-table-card">
                <div className="table-card-head">
                  <div style={{ display: 'flex', gap: 10, alignItems: 'center' }}>
                    <FileText size={18} />
                    <div>
                      <h4 style={{ margin: 0 }}>Official transcript request</h4>
                      <p style={{ margin: 0 }}>Request a certified transcript or alumni verification from the Academic Registrar.</p>
                    </div>
                  </div>
                </div>
                <form className="modal-form-grid" onSubmit={(e) => void requestTranscript(e)}>
                  <label className="modal-form-wide">
                    Purpose / delivery note
                    <textarea name="note" rows={4} required placeholder="e.g. Postgraduate admission or employer verification" />
                  </label>
                  <div className="modal-form-wide">
                    <Button type="submit" loading={requestingTranscript}><FileText size={14} /> Submit transcript request</Button>
                  </div>
                </form>
              </Card>
            </div>
          )}

          {tab === 'career' && (
            <div className="reports-schedule-grid">
              <Card className="live-table-card">
                <div className="table-card-head">
                  <div style={{ display: 'flex', gap: 10, alignItems: 'center' }}>
                    <Briefcase size={18} />
                    <div>
                      <h4 style={{ margin: 0 }}>Record career outcome</h4>
                      <p style={{ margin: 0 }}>Help the institution track graduate destinations and strengthen programmes.</p>
                    </div>
                  </div>
                </div>
                <form className="modal-form-grid" onSubmit={(e) => void submitCareerOutcome(e)}>
                  <label>Employment status
                    <select name="employmentStatus" defaultValue="EMPLOYED">
                      <option value="EMPLOYED">Employed</option>
                      <option value="SELF_EMPLOYED">Self-employed</option>
                      <option value="FURTHER_STUDY">Further study</option>
                      <option value="SEEKING">Seeking employment</option>
                      <option value="UNEMPLOYED">Not in employment</option>
                      <option value="OTHER">Other</option>
                    </select>
                  </label>
                  <label>Employer<input name="employerName" maxLength={200} /></label>
                  <label>Job title<input name="jobTitle" maxLength={160} /></label>
                  <label>Industry<input name="industry" maxLength={120} placeholder="e.g. Health, ICT, Education" /></label>
                  <label>Salary band<input name="salaryBand" maxLength={80} placeholder="e.g. UGX 2M–3M" /></label>
                  <label>Further-study institution<input name="furtherStudyInstitution" maxLength={200} /></label>
                  <label className="modal-form-wide">Notes<textarea name="notes" rows={2} maxLength={1000} /></label>
                  <div className="modal-form-wide">
                    <Button type="submit" loading={recordingOutcome}><Briefcase size={14} /> Record outcome</Button>
                  </div>
                </form>
              </Card>

              <Card className="live-table-card">
                <div className="table-card-head">
                  <div><h4 style={{ margin: 0 }}>My career history ({careerOutcomes.length})</h4></div>
                </div>
                <div className="table-responsive">
                  <table className="data-table live-data-table">
                    <thead><tr><th>Recorded</th><th>Status</th><th>Employer / Role</th><th>Industry</th><th>Salary band</th></tr></thead>
                    <tbody>
                      {careerOutcomes.length ? careerOutcomes.map((c) => (
                        <tr key={c.id}>
                          <td>{new Date(c.recordedAt).toLocaleDateString()}</td>
                          <td><Badge tone="info">{c.employmentStatus.replace(/_/g, ' ')}</Badge></td>
                          <td><strong>{c.employerName ?? '—'}</strong>{c.jobTitle ? <div><small>{c.jobTitle}</small></div> : null}</td>
                          <td>{c.industry ?? '—'}</td>
                          <td>{c.salaryBand ?? '—'}</td>
                        </tr>
                      )) : <TableEmptyRow colSpan={5} message="No career outcomes recorded yet." />}
                    </tbody>
                  </table>
                </div>
              </Card>
            </div>
          )}

          {tab === 'donations' && (
            <div className="reports-schedule-grid">
              <Card className="live-table-card">
                <div className="table-card-head">
                  <div style={{ display: 'flex', gap: 10, alignItems: 'center' }}>
                    <HeartHandshake size={18} />
                    <div>
                      <h4 style={{ margin: 0 }}>Record a donation</h4>
                      <p style={{ margin: 0 }}>Support scholarships, research, or campus initiatives.</p>
                    </div>
                  </div>
                </div>
                <form className="modal-form-grid" onSubmit={(e) => void submitDonation(e)}>
                  <label>Amount<input name="amount" type="number" step="0.01" min="1" required /></label>
                  <label>Currency<input name="currency" defaultValue="UGX" maxLength={3} required /></label>
                  <label>Date<input name="donationDate" type="date" defaultValue={new Date().toISOString().slice(0, 10)} required /></label>
                  <label>Channel
                    <select name="channel">
                      <option value="MOBILE_MONEY">Mobile Money</option>
                      <option value="BANK">Bank Transfer</option>
                      <option value="CARD">Card</option>
                    </select>
                  </label>
                  <label>Purpose<input name="purpose" required placeholder="e.g. Scholarship Fund" /></label>
                  <label>Payment reference<input name="reference" required /></label>
                  <div className="modal-form-wide">
                    <Button type="submit" loading={donating}><HeartHandshake size={14} /> Record donation</Button>
                  </div>
                </form>
              </Card>

              <Card className="live-table-card">
                <div className="table-card-head">
                  <div><h4 style={{ margin: 0 }}>My giving history ({donations.length})</h4></div>
                </div>
                <div className="table-responsive">
                  <table className="data-table live-data-table">
                    <thead><tr><th>Date</th><th>Purpose</th><th>Amount</th><th>Channel</th><th>Reference</th></tr></thead>
                    <tbody>
                      {donations.length ? donations.map((d) => (
                        <tr key={d.id}>
                          <td>{d.donationDate}</td>
                          <td><strong>{d.purpose}</strong></td>
                          <td>{d.amount.toLocaleString()} {d.currency}</td>
                          <td><Badge tone="info">{d.channel.replace(/_/g, ' ')}</Badge></td>
                          <td className="reference-code">{d.reference}</td>
                        </tr>
                      )) : <TableEmptyRow colSpan={5} message="No donations recorded yet." />}
                    </tbody>
                  </table>
                </div>
              </Card>
            </div>
          )}

          {tab === 'mentors' && (
            <Card className="live-table-card">
              <div className="table-card-head">
                <div style={{ display: 'flex', gap: 10, alignItems: 'center' }}>
                  <Users size={18} />
                  <div>
                    <h4 style={{ margin: 0 }}>Alumni mentor directory ({mentors.length})</h4>
                    <p style={{ margin: 0 }}>Graduates who opted in to mentor current students and fellow alumni.</p>
                  </div>
                </div>
              </div>
              <div className="table-responsive">
                <table className="data-table live-data-table">
                  <thead><tr><th>Programme</th><th>Class</th><th>Current role</th><th>Contact</th></tr></thead>
                  <tbody>
                    {mentors.length ? mentors.map((m) => (
                      <tr key={m.alumniId}>
                        <td><strong>{m.programmeName}</strong></td>
                        <td><Badge tone="neutral">{m.graduationYear}</Badge></td>
                        <td>{m.jobTitle ?? '—'}{m.employer ? ` · ${m.employer}` : ''}</td>
                        <td>
                          {m.email ? (
                            <a href={`mailto:${m.email}`} style={{ display: 'inline-flex', alignItems: 'center', gap: 6 }}>
                              <Mail size={13} /> {m.email}
                            </a>
                          ) : '—'}
                        </td>
                      </tr>
                    )) : <TableEmptyRow colSpan={4} message="No alumni have opted in to mentorship yet." />}
                  </tbody>
                </table>
              </div>
            </Card>
          )}
        </>
      )}
    </div>
  )
}
