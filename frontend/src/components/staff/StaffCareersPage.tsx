import { useEffect, useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'
import toast from 'react-hot-toast'
import { admissionsApi, type ApiStaffHiringVacancy } from '../../admissions-api'
import { Button, Card } from '../shared/ui'
import { PhoneNumberInput } from '../shared/PhoneNumberInput'

export function StaffCareersPage() {
  const [vacancies, setVacancies] = useState<ApiStaffHiringVacancy[]>([])
  const [selectedId, setSelectedId] = useState('')
  const [submitted, setSubmitted] = useState(false)
  const [loading, setLoading] = useState(true)
  const selected = vacancies.find((vacancy) => vacancy.id === selectedId)

  useEffect(() => {
    let active = true
    admissionsApi.openStaffHiringVacancies()
      .then((rows) => { if (active) setVacancies(rows) })
      .catch((error) => toast.error(error instanceof Error ? error.message : 'Open vacancies could not be loaded.'))
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [])

  const apply = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!selected) return
    const form = new FormData(event.currentTarget)
    try {
      await admissionsApi.applyForStaffVacancy({
        vacancyId: selected.id,
        firstName: String(form.get('firstName')).trim(),
        lastName: String(form.get('lastName')).trim(),
        email: String(form.get('email')).trim(),
        phone: String(form.get('phone')).trim(),
        coverLetter: String(form.get('coverLetter')).trim(),
      })
      setSubmitted(true)
      toast.success('Application submitted.')
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'Application could not be submitted.')
    }
  }

  return <main className="auth-page">
    <Card className="auth-card">
      <h1>Careers</h1>
      <p>Apply for an open role at this institution.</p>
      {loading ? <p>Loading vacancies…</p> : vacancies.length === 0
        ? <p>There are no open vacancies at this time.</p>
        : <label>Open position<select value={selectedId} onChange={(event) => { setSelectedId(event.target.value); setSubmitted(false) }} required>
          <option value="">Select a position</option>
          {vacancies.map((vacancy) => <option key={vacancy.id} value={vacancy.id}>{vacancy.title} · closes {vacancy.closesOn}</option>)}
        </select></label>}
      {selected && <>
        <p>{selected.description}</p>
        <p><strong>{selected.employmentType}</strong>{selected.department ? ` · ${selected.department}` : ''}</p>
        {submitted ? <p role="status">Your application has been received. The hiring team will contact you by email.</p> : <form className="login-form" onSubmit={(event) => void apply(event)}>
          <label>First name<input name="firstName" required maxLength={80} /></label>
          <label>Last name<input name="lastName" required maxLength={80} /></label>
          <label>Email<input name="email" type="email" required maxLength={180} /></label>
          <label>Phone<PhoneNumberInput name="phone" /></label>
          <label>Cover letter<textarea name="coverLetter" rows={6} required maxLength={3000} /></label>
          <Button className="login-submit" type="submit">Submit application</Button>
        </form>}
      </>}
      <Link to="/login" className="login-link auth-back-link">Back to sign in</Link>
    </Card>
  </main>
}
