import { useEffect, useState, type KeyboardEvent } from 'react'
import { Check, CreditCard, MapPin, RefreshCw, RotateCcw } from 'lucide-react'
import { useAppContext } from '../../app-context'
import { admissionsApi, type ApiProgramme } from '../../admissions-api'
import { Button, KpiCard } from '../shared/ui'
import { AdmissionsDistrictQuotasPanel, AdmissionsFeeRefundsPanel, type AdmissionRefundSummary } from './AdmissionsGovernancePanels'

export function AdmissionsGovernancePage() {
  const { can } = useAppContext()
  const [activeTab, setActiveTab] = useState<'quotas' | 'refunds'>('quotas')
  const [programmes, setProgrammes] = useState<ApiProgramme[]>([])
  const [intakes, setIntakes] = useState<string[]>([])
  const [refundSummary, setRefundSummary] = useState<AdmissionRefundSummary>({ total: 0, pending: 0, approved: 0, paidOut: 0 })
  const [refreshKey, setRefreshKey] = useState(0)
  const [loading, setLoading] = useState(true)
  const [initialized, setInitialized] = useState(false)
  const canManage = can('admissions.manage')
  const refresh = () => setRefreshKey((key) => key + 1)

  useEffect(() => {
    let active = true
    setLoading(true)
    void Promise.all([admissionsApi.academicProgrammes(), admissionsApi.intakes()])
      .then(([progRows, intakeRows]) => {
        if (active) {
          setProgrammes(progRows)
          setIntakes(intakeRows.map((i) => i.name))
          setLoading(false)
          setInitialized(true)
        }
      })
      .catch(() => {
        if (active) {
          setLoading(false)
          setInitialized(true)
        }
      })
    return () => { active = false }
  }, [refreshKey])

  const handleTabKeyDown = (event: KeyboardEvent<HTMLButtonElement>) => {
    let nextTab: typeof activeTab | null = null
    if (event.key === 'ArrowRight' || event.key === 'ArrowLeft') {
      nextTab = activeTab === 'quotas' ? 'refunds' : 'quotas'
    } else if (event.key === 'Home') {
      nextTab = 'quotas'
    } else if (event.key === 'End') {
      nextTab = 'refunds'
    }
    if (!nextTab) return
    event.preventDefault()
    setActiveTab(nextTab)
    document.getElementById(`admissions-governance-${nextTab}-tab`)?.focus()
  }

  if (loading && !initialized) return <div className="page">Loading admissions governance…</div>

  return (
    <div className="page admissions-governance-page">
      {activeTab === 'refunds' && <section className="stats-grid module-kpi-strip" aria-label="Admission fee refund summary">
        <KpiCard label="Total refunds" value={String(refundSummary.total)} detail="Linked to admission fees" tone="blue" icon={RotateCcw} />
        <KpiCard label="Pending review" value={String(refundSummary.pending)} detail="Separation of duties enforced" tone="amber" icon={RotateCcw} />
        <KpiCard label="Approved" value={String(refundSummary.approved)} detail="Awaiting payout reference" tone="teal" icon={Check} />
        <KpiCard label="Paid out" value={String(refundSummary.paidOut)} detail="Completed disbursements" tone="purple" icon={CreditCard} />
      </section>}
      <div className="live-module-tabbar">
        <div className="live-module-tabs admissions-governance-tabs" role="tablist" aria-label="Admissions governance sections">
          <button type="button" role="tab" id="admissions-governance-quotas-tab" aria-controls="admissions-governance-quotas-panel" aria-selected={activeTab === 'quotas'} tabIndex={activeTab === 'quotas' ? 0 : -1} className={activeTab === 'quotas' ? 'live-module-tab active' : 'live-module-tab'} onClick={() => setActiveTab('quotas')} onKeyDown={handleTabKeyDown}>
            <MapPin size={15} /> District quotas
          </button>
          <button type="button" role="tab" id="admissions-governance-refunds-tab" aria-controls="admissions-governance-refunds-panel" aria-selected={activeTab === 'refunds'} tabIndex={activeTab === 'refunds' ? 0 : -1} className={activeTab === 'refunds' ? 'live-module-tab active' : 'live-module-tab'} onClick={() => setActiveTab('refunds')} onKeyDown={handleTabKeyDown}>
            <RotateCcw size={15} /> Fee refunds
          </button>
        </div>
        <Button type="button" variant="outline" size="sm" disabled={loading} onClick={refresh}><RefreshCw size={14} /> Refresh</Button>
      </div>
      <div id="admissions-governance-quotas-panel" role="tabpanel" aria-labelledby="admissions-governance-quotas-tab" hidden={activeTab !== 'quotas'} className="admissions-governance-panel">
        <AdmissionsDistrictQuotasPanel programmes={programmes} intakes={intakes} canManage={canManage} refreshKey={refreshKey} onRefresh={refresh} />
      </div>
      <div id="admissions-governance-refunds-panel" role="tabpanel" aria-labelledby="admissions-governance-refunds-tab" hidden={activeTab !== 'refunds'} className="admissions-governance-panel">
        <AdmissionsFeeRefundsPanel canApprove={canManage} refreshKey={refreshKey} onRefresh={refresh} onSummaryChange={setRefundSummary} />
      </div>
    </div>
  )
}
