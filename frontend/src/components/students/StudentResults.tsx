import { useEffect, useState } from 'react'
import { Award, GraduationCap } from 'lucide-react'
import { admissionsApi, type ApiStudentTranscript } from '../../admissions-api'
import { Badge, Button, Card, EmptyState, KpiCard, Skeleton } from '../shared/ui'

function semesterLabel(semester: ApiStudentTranscript['publishedResults'][number]['semester']) {
  return semester.replace(/_/g, ' ').toLowerCase().replace(/\b\w/g, (letter) => letter.toUpperCase())
}

function progressionLabel(progression: string) {
  return progression.replace(/_/g, ' ').toLowerCase().replace(/\b\w/g, (letter) => letter.toUpperCase())
}

export function StudentResultsPage() {
  const [transcript, setTranscript] = useState<ApiStudentTranscript | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    void admissionsApi.myTranscript()
      .then((response) => { if (active) setTranscript(response) })
      .catch((failure: unknown) => {
        if (active) setError(failure instanceof Error ? failure.message : 'Your published results could not be loaded.')
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [reloadKey])

  if (loading) {
    return <Card className="settings-card" role="status" aria-label="Loading published results">
      <Skeleton className="skeleton-profile-heading" />
      <Skeleton className="skeleton-profile-line" />
      <Skeleton className="skeleton-profile-line" />
    </Card>
  }

  if (error || !transcript) {
    return <Card className="permission-empty" role="alert">
      <div className="permission-empty-icon"><GraduationCap size={24} /></div>
      <h2>Results unavailable</h2>
      <p>{error || 'Your transcript could not be loaded.'}</p>
      <Button type="button" variant="outline" onClick={() => setReloadKey((key) => key + 1)}>Retry</Button>
    </Card>
  }

  const hasResults = transcript.publishedResults.length > 0
  const publishedResults = [...transcript.publishedResults].sort((left, right) =>
    right.academicYear.localeCompare(left.academicYear)
    || right.semester.localeCompare(left.semester)
    || left.courseCode.localeCompare(right.courseCode),
  )

  return <>
    <section className="stats-grid">
      <KpiCard label="GPA" value={hasResults ? transcript.gpa.toFixed(2) : '—'}
        detail={hasResults ? 'Grade point average' : 'No results published yet'}
        tone="blue" icon={Award} />
      <KpiCard label="CGPA" value={hasResults ? transcript.cgpa.toFixed(2) : '—'}
        detail={hasResults ? 'Cumulative grade point average' : 'No results published yet'}
        tone="teal" icon={GraduationCap} />
      <KpiCard label="Published results" value={`${transcript.publishedResults.length}`}
        detail="Official results available to you" tone="purple" icon={Award} />
      <KpiCard label="Progression" value={hasResults ? progressionLabel(transcript.progression) : '—'}
        detail={hasResults ? 'Based on published results' : 'Awaiting published results'}
        tone="amber" icon={GraduationCap} />
    </section>
    <Card className="module-table-card">
      <div className="table-card-head">
        <div><h4>Published transcript</h4><p>Only officially published results are shown.</p></div>
        {hasResults && <Badge tone={transcript.publishedResults.every((result) => result.passStatus) ? 'success' : 'warning'}>
          {transcript.publishedResults.every((result) => result.passStatus) ? 'All published results passed' : 'Review results'}
        </Badge>}
      </div>
      {hasResults ? <div className="table-responsive">
        <table className="data-table" aria-label="Your published transcript">
          <thead><tr><th>Academic period</th><th>Course</th><th>Coursework</th><th>Exam</th><th>Final mark</th><th>Grade</th><th>Grade points</th><th>Outcome</th></tr></thead>
          <tbody>{publishedResults.map((result) => <tr key={result.id}>
            <td>{result.academicYear} · {semesterLabel(result.semester)}</td>
            <td><div className="table-person"><span className="table-avatar"><GraduationCap size={14} /></span>
              <div><strong>{result.courseCode}</strong><small>{result.courseTitle}</small></div>
            </div></td>
            <td>{result.courseworkMark != null ? result.courseworkMark.toFixed(2) : '—'}</td>
            <td>{result.examMark != null ? result.examMark.toFixed(2) : '—'}</td>
            <td><strong>{result.totalScore.toFixed(2)}</strong></td>
            <td><strong>{result.grade}</strong></td>
            <td>{result.gradePoints?.toFixed(2) ?? '—'}</td>
            <td><Badge tone={result.passStatus ? 'success' : 'danger'}>{result.passStatus ? 'Pass' : 'Fail'}</Badge></td>
          </tr>)}</tbody>
        </table>
      </div> : <EmptyState title="No published results yet"
        description="Your transcript will show course grades after the institution publishes them." />}
    </Card>
  </>
}
