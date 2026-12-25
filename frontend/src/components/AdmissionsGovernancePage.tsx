import { AdmissionsDistrictQuotasPanel, AdmissionsFeeRefundsPanel } from './AdmissionsGovernancePanels'

export function AdmissionsGovernancePage() {
  return (
    <div className="page">
      <div className="page-header">
        <h1>Admissions Governance</h1>
        <p>Configure district quotas, sponsorship schemes, and admission fee refunds.</p>
      </div>
      <div className="governance-grid">
        <AdmissionsDistrictQuotasPanel />
        <AdmissionsFeeRefundsPanel canApprove={true} />
      </div>
    </div>
  )
}
