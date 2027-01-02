import { useEffect, useState, type FormEvent } from 'react'
import toast from 'react-hot-toast'
import { CalendarDays, WandSparkles } from 'lucide-react'
import { admissionsApi } from '../../admissions-api'
import { Badge, Button, Card, ErrorState } from '../shared/ui'

export function TimetableSolverWorkspace() {
  const [periods, setPeriods] = useState<Awaited<ReturnType<typeof admissionsApi.academicPeriods>>>([])
  const [periodId, setPeriodId] = useState('')
  const [date, setDate] = useState(new Date().toISOString().slice(0, 10))
  const [startsAt, setStartsAt] = useState('09:00')
  const [endsAt, setEndsAt] = useState('11:00')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [result, setResult] = useState<{ createdSessions: number; conflictOfferingIds: string[] } | null>(null)

  useEffect(() => {
    void admissionsApi.academicPeriods().then((rows) => {
      setPeriods(rows)
      setPeriodId(rows.find((row) => row.active)?.id ?? rows[0]?.id ?? '')
    }).catch((reason: unknown) => setError(reason instanceof Error ? reason.message : 'Periods could not be loaded'))
  }, [])

  const solve = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setBusy(true)
    setError('')
    try {
      const response = await admissionsApi.solveTimetable({ academicPeriodId: periodId, date, startsAt, endsAt })
      setResult(response)
      toast.success(`${response.createdSessions} clash-aware sessions created`)
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'Timetable could not be solved')
    } finally {
      setBusy(false)
    }
  }

  return <Card className="live-form-card">
    <form onSubmit={solve}>
      <div className="live-form-heading"><div><strong>Clash-aware timetable solver</strong><p>Create sessions for active course offerings without room, lecturer, or cohort conflicts.</p></div></div>
      {error && <ErrorState title="Timetable operation failed" description={error} />}
      <div className="live-form-grid">
        <label className="live-field"><span>Academic period</span><select value={periodId} onChange={(event) => setPeriodId(event.target.value)} required>
          <option value="" disabled>Select period</option>{periods.map((period) => <option key={period.id} value={period.id}>{period.academicYear} · {period.semester.replace('_', ' ')}</option>)}
        </select></label>
        <label className="live-field"><span>Session date</span><input type="date" value={date} onChange={(event) => setDate(event.target.value)} required /></label>
        <label className="live-field"><span>Starts</span><input type="time" value={startsAt} onChange={(event) => setStartsAt(event.target.value)} required /></label>
        <label className="live-field"><span>Ends</span><input type="time" value={endsAt} onChange={(event) => setEndsAt(event.target.value)} required /></label>
      </div>
      <Button type="submit" disabled={busy || !periodId}><WandSparkles size={14} />{busy ? 'Solving…' : 'Solve timetable'}</Button>
    </form>
    {result && <div className="live-library-shortcuts">
      <div><CalendarDays size={17} /><strong>{result.createdSessions} sessions created</strong><span>{result.conflictOfferingIds.length ? 'Some offerings remain unresolved' : 'No unresolved offering conflicts'}</span></div>
      {result.conflictOfferingIds.map((id) => <Badge key={id} tone="warning">Conflict: {id}</Badge>)}
    </div>}
  </Card>
}
