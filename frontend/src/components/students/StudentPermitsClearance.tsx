import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { ClipboardCheck, Download, FileCheck2, Lock, RefreshCw, ShieldCheck } from 'lucide-react'
import { createBrandedPdf } from '../../pdf-branding'
import toast from 'react-hot-toast'
import { confirmAction } from '../../lib/alerts'
import { admissionsApi, type ApiExamPermit, type ApiProofOfEnrolment, type ApiSemesterRegistration, type ApiStudentLifecycleSummary } from '../../admissions-api'
import { Badge, Button, Card, ErrorState, KpiCard, TableEmptyRow, TableSkeleton } from '../shared/ui'

export function StudentPermitsClearancePage() {
  const [summary, setSummary] = useState<ApiStudentLifecycleSummary | null>(null)
  const [institutionName, setInstitutionName] = useState('Institution Management System')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)

  const refresh = () => setReloadKey((k) => k + 1)

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    Promise.all([
      admissionsApi.myLifecycleSummary(),
      admissionsApi.currentInstitution().catch(() => null),
    ])
      .then(([data, inst]) => {
        if (!active) return
        setSummary(data)
        if (inst?.name) setInstitutionName(inst.name)
      })
      .catch((err: unknown) => {
        if (active) setError(err instanceof Error ? err.message : 'Clearance and permits could not be loaded.')
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [reloadKey])

  const downloadPermitPdf = (permit: ApiExamPermit) => {
    if (!summary) return
    const { doc, startY, finalize } = createBrandedPdf({
      title: 'EXAMINATIONS OFFICE · OFFICIAL EXAMINATION PERMIT',
      subtitle: permit.permitNumber,
      institutionName,
    })
    doc.setFontSize(10)
    const lines = [
      `Permit Number: ${permit.permitNumber}`,
      `Verification Code: ${permit.verificationCode}`,
      `Candidate Name: ${summary.studentName}`,
      `Student Number: ${summary.studentNumber}`,
      `Examination Session: ${permit.sessionTitle}`,
      `Eligibility Status: ${permit.eligibilityStatus}`,
      `Academic Status: ${permit.academicStatus}`,
      `Financial Status: ${permit.financialStatus}`,
      `Registered Courses: ${permit.courseCodes.join(', ') || 'See semester registration slip'}`,
      `Issued At: ${permit.issuedAt ? new Date(permit.issuedAt).toLocaleString() : 'N/A'}`,
      '',
      'Present this permit with your Student ID at the examination venue.',
      `Verify online using code: ${permit.verificationCode}`,
    ]
    let y = startY
    for (const line of lines) {
      const wrapped = doc.splitTextToSize(line, 180) as string[]
      doc.text(wrapped, 14, y)
      y += wrapped.length * 6.5
    }
    finalize(`${permit.permitNumber}.pdf`)
    toast.success('Examination permit PDF downloaded.')
  }

  const downloadRegistrationPdf = (reg: ApiSemesterRegistration) => {
    if (!summary) return
    const { doc, startY, finalize } = createBrandedPdf({
      title: 'OFFICE OF THE ACADEMIC REGISTRAR · SEMESTER REGISTRATION CONFIRMATION',
      subtitle: reg.confirmationReference,
      institutionName,
    })
    doc.setFontSize(10)
    const lines = [
      `Confirmation Reference: ${reg.confirmationReference}`,
      `Student Name: ${summary.studentName}`,
      `Student Number: ${summary.studentNumber}`,
      `Programme: ${reg.programmeLabel}`,
      `Academic Period: ${reg.periodLabel}`,
      `Year of Study: Year ${reg.yearOfStudy}`,
      `Financial Status: ${reg.financialStatus}`,
      `Registration Status: ${reg.status}`,
      `Registered At: ${new Date(reg.registeredAt).toLocaleString()}`,
    ]
    let y = startY
    for (const line of lines) {
      const wrapped = doc.splitTextToSize(line, 180) as string[]
      doc.text(wrapped, 14, y)
      y += wrapped.length * 6.5
    }
    finalize(`${reg.confirmationReference}.pdf`)
    toast.success('Registration confirmation PDF downloaded.')
  }

  const downloadProofPdf = (poe: ApiProofOfEnrolment) => {
    if (!summary) return
    const { doc, startY, finalize } = createBrandedPdf({
      title: 'OFFICE OF THE ACADEMIC REGISTRAR · OFFICIAL PROOF OF ENROLMENT',
      subtitle: poe.documentNumber,
      institutionName,
    })
    doc.setFontSize(10)
    const lines = [
      `Document Number: ${poe.documentNumber} (v${poe.versionNumber})`,
      `Verification Code: ${poe.verificationCode}`,
      `Student Name: ${summary.studentName}`,
      `Student Number: ${summary.studentNumber}`,
      `Status: ${poe.status}`,
      `Issued At: ${new Date(poe.issuedAt).toLocaleString()}`,
      '',
      `This certifies that ${summary.studentName} is formally enrolled at ${institutionName}.`,
      `Verify authenticity online using code: ${poe.verificationCode}`,
    ]
    let y = startY
    for (const line of lines) {
      const wrapped = doc.splitTextToSize(line, 180) as string[]
      doc.text(wrapped, 14, y)
      y += wrapped.length * 6.5
    }
    finalize(`${poe.documentNumber}.pdf`)
    toast.success('Proof of Enrolment PDF downloaded.')
  }

  const latestClearance = summary?.clearances[0] ?? null

  return <>
    <header className="live-module-heading live-module-heading-actions-only">
      <div className="toolbar-actions">
        <Link className="ui-button ui-button-outline" to="/student/finance">Finance & invoices</Link>
        <Link className="ui-button ui-button-outline" to="/student/registrations">Course registrations</Link>
        <Link className="ui-button ui-button-outline" to="/student/documents">Official documents</Link>
        <Button type="button" variant="outline" onClick={() => void admissionsApi.downloadMyStudentIdCardPdf().then((blob) => {
          const url = URL.createObjectURL(blob); const a = document.createElement('a'); a.href = url; a.download = 'student-id-card.pdf'; a.click(); URL.revokeObjectURL(url); toast.success('Digital ID Card PDF downloaded.')
        }).catch((err) => toast.error(err instanceof Error ? err.message : 'ID card PDF unavailable.'))}><Download size={14} /> Print ID Card</Button>
        <Button type="button" variant="outline" onClick={() => { void confirmAction({ title: 'Replace lost Student ID Card?', text: 'This will mark your current Student ID Card as lost and issue a replacement.', confirmText: 'Issue replacement', tone: 'warning' }).then((ok) => { if (!ok) return; void admissionsApi.reportLostStudentIdCard().then(() => { toast.success('Replacement Student ID issued.'); refresh() }).catch((err) => toast.error(err instanceof Error ? err.message : 'Could not replace ID card.')) }) }}>Replace lost ID</Button>
        <Button type="button" variant="outline" onClick={refresh}><RefreshCw size={14} /> Refresh</Button>
      </div>
    </header>

    {error && <ErrorState title="Clearance and permits unavailable" description={error} onRetry={refresh} />}
    {loading && <TableSkeleton rows={4} columns={5} label="Loading your clearance and permits" />}

    {!loading && !error && summary && <>
      <section className="stats-grid module-kpi-strip" aria-label="Student clearance summary">
        <KpiCard label="Student number" value={summary.studentNumber} detail={summary.studentName} tone="blue" icon={ShieldCheck} />
        <KpiCard label="Financial clearance" value={latestClearance ? latestClearance.status.replace(/_/g, ' ') : 'Not evaluated'} detail={latestClearance?.notes ?? 'Evaluated at registration/permits'} tone={latestClearance?.eligible ? 'teal' : 'amber'} icon={ShieldCheck} />
        <KpiCard label="Active holds" value={String(summary.activeHolds.length)} detail={summary.activeHolds.length ? 'Contact Finance Office' : 'No active financial holds'} tone={summary.activeHolds.length ? 'amber' : 'teal'} icon={Lock} />
        <KpiCard label="Semester registrations" value={String(summary.semesterRegistrations.length)} detail="Confirmed periods" tone="purple" icon={ClipboardCheck} />
        <KpiCard label="Exam permits" value={String(summary.examPermits.filter((p) => p.eligibilityStatus === 'PERMIT_GENERATED').length)} detail={`${summary.examPermits.length} total evaluations`} tone="teal" icon={FileCheck2} />
      </section>

      {summary.activeHolds.length > 0 && <Card className="live-table-card" role="alert">
        <div className="table-card-head"><div><h4>Active financial holds</h4><p>Resolve these holds with the Finance Office to restore registration and permit eligibility.</p></div></div>
        <div className="table-responsive"><table className="data-table live-data-table">
          <thead><tr><th>Reason</th><th>Placed on</th></tr></thead>
          <tbody>{summary.activeHolds.map((h) => <tr key={h.id}><td>{h.reason}</td><td>{new Date(h.placedAt).toLocaleString()}</td></tr>)}</tbody>
        </table></div>
      </Card>}

      {(!summary.enrolmentVerification || summary.enrolmentVerification.status !== 'VERIFIED') && <Card className="live-table-card">
        <div className="table-card-head">
          <div>
            <h4>Enrolment verification checklist</h4>
            <p>Status: <Badge tone={summary.enrolmentVerification?.status === 'REJECTED' ? 'danger' : 'warning'}>{summary.enrolmentVerification?.status ?? 'NOT_STARTED'}</Badge>{summary.enrolmentVerification?.notes ? ` · ${summary.enrolmentVerification.notes}` : ''}</p>
          </div>
        </div>
        <form className="modal-form-grid" onSubmit={(e) => {
          e.preventDefault()
          const form = new FormData(e.currentTarget)
          void admissionsApi.submitMyEnrolmentVerification(String(form.get('notes')).trim() || undefined)
            .then((v) => { toast.success(`Enrolment verification submitted (${v.status}).`); refresh() })
            .catch((err) => toast.error(err instanceof Error ? err.message : 'Could not submit self-verification.'))
        }}>
          <label className="modal-form-wide">Confirm your details & submit for Registry approval (notes optional)<input name="notes" maxLength={500} placeholder="e.g. Confirming ID, offer acceptance, and fee payment for verification" /></label>
          <div className="modal-form-wide"><Button type="submit">Submit enrolment self-verification</Button></div>
        </form>
      </Card>}

      <Card className="live-table-card">
        <div className="table-card-head"><div><h4>Proof of Enrolment</h4><p>{summary.proofOfEnrolments.length} issued record(s)</p></div></div>
        <div className="table-responsive"><table className="data-table live-data-table">
          <thead><tr><th>Document #</th><th>Verification code</th><th>Version</th><th>Status</th><th>Issued</th><th>Download</th></tr></thead>
          <tbody>{summary.proofOfEnrolments.length ? summary.proofOfEnrolments.map((poe) => <tr key={poe.id}>
            <td className="reference-code">{poe.documentNumber}</td><td><code>{poe.verificationCode}</code></td>
            <td>v{poe.versionNumber}</td><td><Badge tone={poe.status === 'REVOKED' ? 'danger' : 'success'}>{poe.status}</Badge></td>
            <td>{new Date(poe.issuedAt).toLocaleString()}</td>
            <td>{poe.status !== 'REVOKED' ? <Button type="button" size="sm" variant="outline" onClick={() => downloadProofPdf(poe)}><Download size={13} /> Proof PDF</Button> : '—'}</td>
          </tr>) : <TableEmptyRow colSpan={6} message="No Proof of Enrolment issued yet." />}</tbody>
        </table></div>
      </Card>

      {(!summary.enrolmentVerification || summary.enrolmentVerification.status !== 'VERIFIED') && <Card className="live-table-card">
        <div className="table-card-head">
          <div>
            <h4>Enrolment verification checklist</h4>
            <p>Status: <Badge tone={summary.enrolmentVerification?.status === 'REJECTED' ? 'danger' : 'warning'}>{summary.enrolmentVerification?.status ?? 'NOT_STARTED'}</Badge>{summary.enrolmentVerification?.notes ? ` · ${summary.enrolmentVerification.notes}` : ''}</p>
          </div>
        </div>
        <form className="modal-form-grid" onSubmit={(e) => {
          e.preventDefault()
          const form = new FormData(e.currentTarget)
          void admissionsApi.submitMyEnrolmentVerification(String(form.get('notes')).trim() || undefined)
            .then((v) => { toast.success(`Enrolment verification submitted (${v.status}).`); refresh() })
            .catch((err) => toast.error(err instanceof Error ? err.message : 'Could not submit self-verification.'))
        }}>
          <label className="modal-form-wide">Confirm your details & submit for Registry approval (notes optional)<input name="notes" maxLength={500} placeholder="e.g. Confirming ID, offer acceptance, and fee payment for verification" /></label>
          <div className="modal-form-wide"><Button type="submit">Submit enrolment self-verification</Button></div>
        </form>
      </Card>}

      <Card className="live-table-card">
        <div className="table-card-head"><div><h4>Fee assessments</h4><p>{summary.feeAssessments.length} assessment(s)</p></div></div>
        <div className="table-responsive"><table className="data-table live-data-table">
          <thead><tr><th>Period</th><th>Programme</th><th>Tuition</th><th>Compulsory</th><th>Prev balance</th><th>Scholarship</th><th>Total assessed</th></tr></thead>
          <tbody>{summary.feeAssessments.length ? summary.feeAssessments.map((a) => <tr key={a.id}>
            <td><strong>{a.periodLabel}</strong></td><td>{a.programmeLabel}</td>
            <td>{a.currency} {a.tuitionAmount.toLocaleString()}</td><td>{a.compulsoryAmount.toLocaleString()}</td>
            <td>{a.previousBalance.toLocaleString()}</td><td>-{a.discountOrScholarship.toLocaleString()}</td>
            <td><strong>{a.currency} {a.totalAssessed.toLocaleString()}</strong></td>
          </tr>) : <TableEmptyRow colSpan={7} message="No fee assessments recorded yet." />}</tbody>
        </table></div>
      </Card>

      {(!summary.enrolmentVerification || summary.enrolmentVerification.status !== 'VERIFIED') && <Card className="live-table-card">
        <div className="table-card-head">
          <div>
            <h4>Enrolment verification checklist</h4>
            <p>Status: <Badge tone={summary.enrolmentVerification?.status === 'REJECTED' ? 'danger' : 'warning'}>{summary.enrolmentVerification?.status ?? 'NOT_STARTED'}</Badge>{summary.enrolmentVerification?.notes ? ` · ${summary.enrolmentVerification.notes}` : ''}</p>
          </div>
        </div>
        <form className="modal-form-grid" onSubmit={(e) => {
          e.preventDefault()
          const form = new FormData(e.currentTarget)
          void admissionsApi.submitMyEnrolmentVerification(String(form.get('notes')).trim() || undefined)
            .then((v) => { toast.success(`Enrolment verification submitted (${v.status}).`); refresh() })
            .catch((err) => toast.error(err instanceof Error ? err.message : 'Could not submit self-verification.'))
        }}>
          <label className="modal-form-wide">Confirm your details & submit for Registry approval (notes optional)<input name="notes" maxLength={500} placeholder="e.g. Confirming ID, offer acceptance, and fee payment for verification" /></label>
          <div className="modal-form-wide"><Button type="submit">Submit enrolment self-verification</Button></div>
        </form>
      </Card>}

      <Card className="live-table-card">
        <div className="table-card-head"><div><h4>Examination permits</h4><p>{summary.examPermits.length} permit record(s)</p></div></div>
        <div className="table-responsive"><table className="data-table live-data-table">
          <thead><tr><th>Permit #</th><th>Session</th><th>Verification code</th><th>Academic</th><th>Financial</th><th>Status</th><th>Download</th></tr></thead>
          <tbody>{summary.examPermits.length ? summary.examPermits.map((p) => <tr key={p.id}>
            <td className="reference-code">{p.permitNumber}</td><td><strong>{p.sessionTitle}</strong></td>
            <td><code>{p.verificationCode}</code></td><td>{p.academicStatus}</td><td>{p.financialStatus}</td>
            <td><Badge tone={p.eligibilityStatus === 'PERMIT_GENERATED' ? 'success' : p.eligibilityStatus === 'PERMIT_REVOKED' ? 'danger' : 'warning'}>{p.eligibilityStatus}</Badge>{p.reason && <small>{p.reason}</small>}</td>
            <td>{p.eligibilityStatus === 'PERMIT_GENERATED' ? <Button type="button" size="sm" variant="outline" onClick={() => downloadPermitPdf(p)}><Download size={13} /> Permit PDF</Button> : '—'}</td>
          </tr>) : <TableEmptyRow colSpan={7} message="No examination permits issued yet." />}</tbody>
        </table></div>
      </Card>

      {(!summary.enrolmentVerification || summary.enrolmentVerification.status !== 'VERIFIED') && <Card className="live-table-card">
        <div className="table-card-head">
          <div>
            <h4>Enrolment verification checklist</h4>
            <p>Status: <Badge tone={summary.enrolmentVerification?.status === 'REJECTED' ? 'danger' : 'warning'}>{summary.enrolmentVerification?.status ?? 'NOT_STARTED'}</Badge>{summary.enrolmentVerification?.notes ? ` · ${summary.enrolmentVerification.notes}` : ''}</p>
          </div>
        </div>
        <form className="modal-form-grid" onSubmit={(e) => {
          e.preventDefault()
          const form = new FormData(e.currentTarget)
          void admissionsApi.submitMyEnrolmentVerification(String(form.get('notes')).trim() || undefined)
            .then((v) => { toast.success(`Enrolment verification submitted (${v.status}).`); refresh() })
            .catch((err) => toast.error(err instanceof Error ? err.message : 'Could not submit self-verification.'))
        }}>
          <label className="modal-form-wide">Confirm your details & submit for Registry approval (notes optional)<input name="notes" maxLength={500} placeholder="e.g. Confirming ID, offer acceptance, and fee payment for verification" /></label>
          <div className="modal-form-wide"><Button type="submit">Submit enrolment self-verification</Button></div>
        </form>
      </Card>}

      <Card className="live-table-card">
        <div className="table-card-head"><div><h4>Semester registration confirmations</h4><p>{summary.semesterRegistrations.length} confirmed registration(s)</p></div></div>
        <div className="table-responsive"><table className="data-table live-data-table">
          <thead><tr><th>Confirmation #</th><th>Period</th><th>Programme</th><th>Year</th><th>Financial status</th><th>Download</th></tr></thead>
          <tbody>{summary.semesterRegistrations.length ? summary.semesterRegistrations.map((r) => <tr key={r.id}>
            <td className="reference-code">{r.confirmationReference}</td><td><strong>{r.periodLabel}</strong></td>
            <td>{r.programmeLabel}</td><td>Year {r.yearOfStudy}</td>
            <td><Badge tone="success">{r.financialStatus}</Badge></td>
            <td><Button type="button" size="sm" variant="outline" onClick={() => downloadRegistrationPdf(r)}><Download size={13} /> Confirmation PDF</Button></td>
          </tr>) : <TableEmptyRow colSpan={6} message="No semester registrations confirmed yet." />}</tbody>
        </table></div>
      </Card>
    </>}
  </>
}
