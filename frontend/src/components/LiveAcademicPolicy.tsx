import { useEffect, useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'
import toast from 'react-hot-toast'
import { Building2, ListTree, Plus, RefreshCw, ShieldCheck } from 'lucide-react'
import { useAppContext } from '../app-context'
import {
  admissionsApi,
  type ApiAcademicProgramme,
  type ApiAcademicCourse,
  type ApiCampus,
  type ApiCurriculum,
  type ApiGradingScale,
} from '../admissions-api'
import { Badge, Button, Card, ErrorState, TableEmptyRow, TableSkeleton } from './ui'

const tabs = [
  { label: 'Institutions & campuses', href: '/academics/institutions', icon: Building2 },
  { label: 'Curricula', href: '/academics/curricula', icon: ListTree },
  { label: 'Grading', href: '/academics/grading', icon: ShieldCheck },
]

export function LiveAcademicPolicy({ path }: { path: string }) {
  const { can } = useAppContext()
  const [refreshKey, setRefreshKey] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [campuses, setCampuses] = useState<ApiCampus[]>([])
  const [programmes, setProgrammes] = useState<ApiAcademicProgramme[]>([])
  const [courses, setCourses] = useState<ApiAcademicCourse[]>([])
  const [curricula, setCurricula] = useState<ApiCurriculum[]>([])
  const [grading, setGrading] = useState<ApiGradingScale[]>([])

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    void (async () => {
      try {
        if (path === '/academics/institutions') {
          setCampuses(await admissionsApi.campuses())
        } else if (path === '/academics/curricula') {
          const [programmeRows, courseRows, curriculumRows] = await Promise.all([
            admissionsApi.academicProgrammes(),
            admissionsApi.academicCourses(),
            admissionsApi.curricula(),
          ])
          if (active) {
            setProgrammes(programmeRows)
            setCourses(courseRows)
            setCurricula(curriculumRows)
          }
        } else if (path === '/academics/grading') {
          setGrading(await admissionsApi.gradingScales())
        }
      } catch (reason) {
        if (active) setError(reason instanceof Error ? reason.message : 'Academic policy data could not be loaded.')
      } finally {
        if (active) setLoading(false)
      }
    })()
    return () => { active = false }
  }, [path, refreshKey])

  if (!can('academics.view')) return <Card className="permission-empty"><h2>Permission required</h2><p>Your role does not have access to academic policy.</p></Card>
  const refresh = () => setRefreshKey((value) => value + 1)
  const heading = path === '/academics/institutions'
    ? ['Institutions & campuses', 'Manage tenant-owned campus records.']
    : path === '/academics/curricula'
      ? ['Curriculum & credit units', 'Create versioned programme curricula and course progression rules.']
      : ['Grading systems', 'Configure effective grading scales and pass/fail bands.']

  return <section className="live-academic-page">
    <header className="live-module-heading"><div><span className="eyebrow">Academic structure</span><h1>{heading[0]}</h1><p>{heading[1]}</p></div><Button variant="outline" onClick={refresh}><RefreshCw size={15} /> Refresh</Button></header>
    <nav className="live-module-tabs" aria-label="Academic policy workflows">
      {tabs.map(({ label, href, icon: Icon }) => <Link key={href} to={href} className={path === href ? 'live-module-tab active' : 'live-module-tab'}><Icon size={15} />{label}</Link>)}
    </nav>
    {error ? <ErrorState title="Academic policy could not be loaded" description={error} onRetry={refresh} /> :
      path === '/academics/institutions' ? <CampusPage campuses={campuses} loading={loading} onChanged={refresh} /> :
        path === '/academics/curricula' ? <CurriculumPage programmes={programmes} courses={courses} curricula={curricula} loading={loading} onChanged={refresh} /> :
          <GradingPage scales={grading} loading={loading} onChanged={refresh} />}
  </section>
}

function CampusPage({ campuses, loading, onChanged }: { campuses: ApiCampus[]; loading: boolean; onChanged: () => void }) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setBusy(true); setError('')
    try {
      await admissionsApi.createCampus({
        code: String(form.get('code')).trim(),
        name: String(form.get('name')).trim(),
        location: String(form.get('location')).trim() || undefined,
        active: true,
      })
      ;(event.currentTarget as HTMLFormElement).reset()
      toast.success('Campus created.')
      onChanged()
    } catch (reason) { setError(reason instanceof Error ? reason.message : 'Campus could not be created.') }
    finally { setBusy(false) }
  }
  return <>
    <Card className="live-form-card"><form onSubmit={submit}><div className="live-form-heading"><strong>Add campus</strong></div><div className="live-form-grid">
      <label className="live-field"><span>Campus code</span><input name="code" required maxLength={24} /></label>
      <label className="live-field"><span>Campus name</span><input name="name" required maxLength={150} /></label>
      <label className="live-field"><span>Location</span><input name="location" maxLength={200} /></label>
    </div>{error && <p className="live-form-error">{error}</p>}<Button type="submit" loading={busy}><Plus size={14} /> Create campus</Button></form></Card>
    {loading ? <TableSkeleton rows={4} columns={4} label="Loading campuses" /> : <Card className="live-table-card"><div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Campus</th><th>Location</th><th>Status</th></tr></thead><tbody>{campuses.length === 0 ? <TableEmptyRow colSpan={3} message="No campuses have been configured." /> : campuses.map((campus) => <tr key={campus.id}><td><strong>{campus.name}</strong><small>{campus.code}</small></td><td>{campus.location || '—'}</td><td><Badge tone={campus.active ? 'success' : 'neutral'}>{campus.active ? 'Active' : 'Inactive'}</Badge></td></tr>)}</tbody></table></div></Card>}
  </>
}

function CurriculumPage({ programmes, courses, curricula, loading, onChanged }: {
  programmes: ApiAcademicProgramme[]
  courses: ApiAcademicCourse[]
  curricula: ApiCurriculum[]
  loading: boolean
  onChanged: () => void
}) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    const courseIds = String(form.get('courseIds')).split(',').map((value) => value.trim()).filter(Boolean)
    if (!courseIds.length) { setError('Add at least one course unit ID.'); return }
    setBusy(true); setError('')
    try {
      await admissionsApi.createCurriculum({
        code: String(form.get('code')).trim(),
        name: String(form.get('name')).trim(),
        programmeId: String(form.get('programmeId')),
        academicYear: String(form.get('academicYear')).trim(),
        items: courseIds.map((courseUnitId) => ({
          courseUnitId,
          yearLevel: Number(form.get('yearLevel')),
          semester: String(form.get('semester')) as 'SEMESTER_ONE' | 'SEMESTER_TWO' | 'SUMMER',
          requirementType: String(form.get('requirementType')) as 'REQUIRED' | 'ELECTIVE',
        })),
      })
      ;(event.currentTarget as HTMLFormElement).reset()
      toast.success('Curriculum draft created.')
      onChanged()
    } catch (reason) { setError(reason instanceof Error ? reason.message : 'Curriculum could not be created.') }
    finally { setBusy(false) }
  }
  const publish = async (id: string) => {
    setBusy(true)
    try { await admissionsApi.publishCurriculum(id); toast.success('Curriculum published and locked.'); onChanged() }
    catch (reason) { setError(reason instanceof Error ? reason.message : 'Curriculum could not be published.') }
    finally { setBusy(false) }
  }
  return <>
    <Card className="live-form-card"><form onSubmit={submit}><div className="live-form-heading"><strong>Create curriculum draft</strong></div><div className="live-form-grid">
      <label className="live-field"><span>Code</span><input name="code" required maxLength={24} /></label>
      <label className="live-field"><span>Name / version</span><input name="name" required maxLength={150} /></label>
      <label className="live-field"><span>Programme</span><select name="programmeId" required defaultValue=""><option value="" disabled>Select programme</option>{programmes.map((programme) => <option value={programme.id} key={programme.id}>{programme.code} — {programme.name}</option>)}</select></label>
      <label className="live-field"><span>Academic year</span><input name="academicYear" required maxLength={9} placeholder="2026/27" /></label>
      <label className="live-field"><span>Year level</span><input name="yearLevel" type="number" min="1" defaultValue="1" required /></label>
      <label className="live-field"><span>Semester</span><select name="semester"><option value="SEMESTER_ONE">Semester I</option><option value="SEMESTER_TWO">Semester II</option><option value="SUMMER">Summer</option></select></label>
      <label className="live-field"><span>Requirement</span><select name="requirementType"><option value="REQUIRED">Required</option><option value="ELECTIVE">Elective</option></select></label>
      <label className="live-field"><span>Course unit IDs</span><input name="courseIds" required placeholder="Comma-separated IDs" /></label>
    </div>{error && <p className="live-form-error">{error}</p>}<Button type="submit" loading={busy}><Plus size={14} /> Create draft</Button></form></Card>
    {loading ? <TableSkeleton rows={5} columns={6} label="Loading curricula" /> : <Card className="live-table-card"><div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Curriculum</th><th>Programme</th><th>Year</th><th>Credits</th><th>Status</th><th>Action</th></tr></thead><tbody>{curricula.length === 0 ? <TableEmptyRow colSpan={6} message="No curricula have been created." /> : curricula.map((curriculum) => <tr key={curriculum.id}><td><strong>{curriculum.name}</strong><small>{curriculum.code}</small></td><td>{curriculum.programmeCode}</td><td>{curriculum.academicYear}</td><td>{curriculum.totalCredits}</td><td><Badge tone={curriculum.status === 'PUBLISHED' ? 'success' : 'neutral'}>{curriculum.status}</Badge></td><td>{curriculum.status === 'DRAFT' && <Button size="sm" variant="outline" disabled={busy} onClick={() => void publish(curriculum.id)}>Publish</Button>}</td></tr>)}</tbody></table></div></Card>}
  </>
}

function GradingPage({ scales, loading, onChanged }: { scales: ApiGradingScale[]; loading: boolean; onChanged: () => void }) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    const lines = String(form.get('bands')).split('\n').map((line) => line.trim()).filter(Boolean)
    const bands = lines.map((line) => {
      const [grade, minimum, maximum, points, pass] = line.split('|').map((value) => value.trim())
      return { grade, minimumScore: Number(minimum), maximumScore: Number(maximum), gradePoints: points ? Number(points) : null, passGrade: (pass ?? 'true').toLowerCase() !== 'false' }
    })
    if (!bands.length) { setError('Add at least one grade band.'); return }
    setBusy(true); setError('')
    try {
      await admissionsApi.createGradingScale({
        code: String(form.get('code')).trim(),
        name: String(form.get('name')).trim(),
        awardLevel: String(form.get('awardLevel')),
        scaleType: String(form.get('scaleType')),
        minimumScore: Number(form.get('minimumScore')),
        maximumScore: Number(form.get('maximumScore')),
        passMark: Number(form.get('passMark')),
        effectiveFrom: String(form.get('effectiveFrom')),
        bands,
      })
      ;(event.currentTarget as HTMLFormElement).reset()
      toast.success('Grading scale created.')
      onChanged()
    } catch (reason) { setError(reason instanceof Error ? reason.message : 'Grading scale could not be created.') }
    finally { setBusy(false) }
  }
  return <>
    <Card className="live-form-card"><form onSubmit={submit}><div className="live-form-heading"><strong>Create grading scale</strong></div><div className="live-form-grid">
      <label className="live-field"><span>Code</span><input name="code" required maxLength={24} /></label>
      <label className="live-field"><span>Name</span><input name="name" required maxLength={150} /></label>
      <label className="live-field"><span>Award level</span><select name="awardLevel"><option>Bachelor</option><option>Diploma</option><option>Certificate</option><option>Master</option><option>Doctorate</option></select></label>
      <label className="live-field"><span>Scale type</span><select name="scaleType"><option>Percentage</option><option>Letter grade</option><option>Grade point average</option><option>Pass / fail</option></select></label>
      <label className="live-field"><span>Minimum</span><input name="minimumScore" type="number" min="0" step="0.001" required /></label>
      <label className="live-field"><span>Maximum</span><input name="maximumScore" type="number" min="0" step="0.001" required /></label>
      <label className="live-field"><span>Pass mark</span><input name="passMark" type="number" min="0" step="0.001" required /></label>
      <label className="live-field"><span>Effective from</span><input name="effectiveFrom" type="date" required /></label>
      <label className="live-field"><span>Grade bands</span><textarea name="bands" required rows={5} placeholder="A | 80 | 100 | 5 | true&#10;F | 0 | 49 | 0 | false" /></label>
    </div>{error && <p className="live-form-error">{error}</p>}<Button type="submit" loading={busy}><Plus size={14} /> Create scale</Button></form></Card>
    {loading ? <TableSkeleton rows={5} columns={5} label="Loading grading scales" /> : <Card className="live-table-card"><div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Scale</th><th>Award level</th><th>Range</th><th>Effective</th><th>Status</th></tr></thead><tbody>{scales.length === 0 ? <TableEmptyRow colSpan={5} message="No grading scales have been created." /> : scales.map((scale) => <tr key={scale.id}><td><strong>{scale.name}</strong><small>{scale.code}</small></td><td>{scale.awardLevel}</td><td>{scale.minimumScore}–{scale.maximumScore} (pass {scale.passMark})</td><td>{scale.effectiveFrom}</td><td><Badge tone={scale.active ? 'success' : 'neutral'}>{scale.active ? 'Active' : 'Inactive'}</Badge></td></tr>)}</tbody></table></div></Card>}
  </>
}
