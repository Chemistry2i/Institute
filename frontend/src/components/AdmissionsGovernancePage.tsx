import { useEffect, useState } from 'react'
import { useAppContext } from '../app-context'
import { admissionsApi, type ApiProgramme } from '../admissions-api'
import { AdmissionsDistrictQuotasPanel, AdmissionsFeeRefundsPanel } from './AdmissionsGovernancePanels'

export function AdmissionsGovernancePage() {
  const { can } = useAppContext()
  const [programmes, setProgrammes] = useState<ApiProgramme[]>([])
  const [intakes, setIntakes] = useState<string[]>([])
  const [loading, setLoading] = useState(true)
  const canManage = can('admissions.manage')

  useEffect(() => {
    let active = true
    setLoading(true)
    void Promise.all([admissionsApi.academicProgrammes(), admissionsApi.intakes()])
      .then(([progRows, intakeRows]) => {
        if (active) {
          setProgrammes(progRows)
          setIntakes(intakeRows.map((i) => i.name))
          setLoading(false)
        }
      })
      .catch(() => {
        if (active) setLoading(false)
      })
    return () => { active = false }
  }, [])

  if (loading) return <div className="page">Loading admissions governance…</div>

  return (
    <div className="page">
      <div className="page-header">
        <h1>Admissions Governance</h1>
        <p>Configure district quotas, sponsorship schemes, and admission fee refunds.</p>
      </div>
      <div className="governance-grid">
        <AdmissionsDistrictQuotasPanel programmes={programmes} intakes={intakes} canManage={canManage} />
        <AdmissionsFeeRefundsPanel canApprove={canManage} />
      </div>
    </div>
  )
}
