import { useEffect, useState } from 'react'
import { CircleAlert, CircleCheck, Layers, RefreshCw } from 'lucide-react'
import { admissionsApi, type ApiOperationalSummary } from '../../admissions-api'
import { useAppContext } from '../../app-context'
import { Badge, Button, Card, ContentSkeleton, EmptyNotice, ErrorState, KpiCard } from './ui'

const moduleCodes: Record<string, string> = {
  '/admissions': 'ADMISSIONS',
  '/examinations': 'EXAMINATIONS',
  '/finance': 'FINANCE',
  '/library': 'LIBRARY',
  '/staff': 'HUMAN_RESOURCES',
  '/accommodation': 'ACCOMMODATION',
  '/welfare': 'WELFARE',
  '/communications': 'COMMUNICATIONS',
  '/scholarships': 'SCHOLARSHIPS',
  '/learning': 'LEARNING',
  '/internship': 'INTERNSHIP',
  '/graduation': 'GRADUATION',
  '/quality': 'QUALITY',
  '/procurement': 'PROCUREMENT',
  '/reports': 'REPORTS',
  '/administration': 'ADMINISTRATION',
}

export function ModuleOverviewCharts({ path }: { path: string }) {
  const { can } = useAppContext()
  const [summaries, setSummaries] = useState<ApiOperationalSummary[] | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [refreshKey, setRefreshKey] = useState(0)
  const [lastRefreshedAt, setLastRefreshedAt] = useState<string | null>(null)
  const moduleCode = moduleCodes[path]

  useEffect(() => {
    let active = true
    if (!can('reports.view')) {
      setLoading(false)
      setSummaries(null)
      setError('')
      return () => { active = false }
    }

    setLoading(true)
    setError('')
    void admissionsApi.operationalSummaries()
      .then((result) => {
        if (active) {
          setSummaries(result)
          setLastRefreshedAt(new Date().toISOString())
        }
      })
      .catch((reason: unknown) => {
        if (active) setError(reason instanceof Error ? reason.message : 'Operational summaries could not be loaded.')
      })
      .finally(() => {
        if (active) setLoading(false)
      })

    return () => { active = false }
  }, [can, refreshKey])

  const summary = summaries?.find((item) => item.module === moduleCode)
  const sourceLabel = loading
    ? 'Loading live summary'
    : error
      ? 'Live summary unavailable'
      : !can('reports.view')
        ? 'Access restricted'
        : summary
          ? 'Live server summary'
          : 'No live summary'
  const sourceTone = summary && !loading && !error ? 'success' : error ? 'danger' : 'neutral'

  return <div className="module-overview-analytics">
    <section aria-label={`${path.slice(1)} operational record summary`}>
      <Card className="module-overview-chart-card">
      <div className="card-header">
        <div>
          <h2>Operational record summary</h2>
          <p>Tenant-scoped counts for generic operational records only; these are not totals for the full domain module.</p>
        </div>
        <div className="module-summary-actions">
          <span role="status" aria-live="polite"><Badge tone={sourceTone}>{sourceLabel}</Badge></span>
          <Button type="button" variant="outline" size="sm" onClick={() => setRefreshKey((key) => key + 1)}
            disabled={loading || !can('reports.view')} aria-label="Refresh operational record summary">
            <RefreshCw size={14} /> Refresh
          </Button>
        </div>
      </div>
      {lastRefreshedAt && <p className="module-summary-timestamp">Last successful refresh: <time dateTime={lastRefreshedAt}>{new Date(lastRefreshedAt).toLocaleString()}</time></p>}
      {loading ? <ContentSkeleton compact label="Loading operational record summary" /> :
        error ? <ErrorState title="Operational summary unavailable" description={error}
          onRetry={() => setRefreshKey((key) => key + 1)} /> :
          !can('reports.view') ? <EmptyNotice>Report access is required to view operational summaries.</EmptyNotice> :
            !moduleCode ? <EmptyNotice>No live operational summary is available for this work area yet.</EmptyNotice> :
              !summary ? <EmptyNotice>The server did not return an operational summary for this work area.</EmptyNotice> :
                <div className="stats-grid module-kpi-strip">
                  <KpiCard label="Operational records" value={String(summary.total)} detail="Generic records in this module" tone="blue" icon={Layers} />
                  <KpiCard label="Needs attention" value={String(summary.needsAttention)} detail="Generic records flagged for follow-up" tone="amber" icon={CircleAlert} />
                  <KpiCard label="Approved or published" value={String(summary.approvedOrPublished)} detail="Generic records in completed states" tone="teal" icon={CircleCheck} />
                </div>}
      </Card>
    </section>
  </div>
}
