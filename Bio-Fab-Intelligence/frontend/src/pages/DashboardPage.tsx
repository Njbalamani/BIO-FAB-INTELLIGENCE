import { Link } from 'react-router-dom';
import {
  Area,
  AreaChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
  Bar,
  BarChart,
} from 'recharts';
import { useApi } from '../lib/hooks';
import type { Kpis, Overview, TrendPoint } from '../lib/types';
import { Card, ErrorBanner, PageHeader, Spinner, StatCard } from '../components/ui';
import { fmtNum, fmtPercent } from '../lib/format';

export default function DashboardPage() {
  const overview = useApi<Overview>('/analytics/overview');
  const kpis = useApi<Kpis>('/analytics/kpis');
  const trend = useApi<TrendPoint[]>('/analytics/production-trend', { days: 14 });
  const aiHealth = useApi<{ healthy: boolean; service: string }>('/analytics/ai-health');

  if (overview.loading) return <Spinner label="Loading dashboard…" />;

  return (
    <div>
      <PageHeader
        title="Operations Dashboard"
        subtitle="Live snapshot derived from persisted operational data (synthetic demo dataset)."
      />
      {overview.error && <ErrorBanner message={overview.error} />}

      <div className="grid grid-cols-2 gap-4 md:grid-cols-3 xl:grid-cols-6">
        <StatCard label="Facilities" value={overview.data?.facilities ?? '—'} />
        <StatCard label="Production Lines" value={overview.data?.productionLines ?? '—'} />
        <StatCard
          label="Bioreactors Running"
          value={`${overview.data?.bioreactorsRunning ?? 0}/${overview.data?.bioreactors ?? 0}`}
          hint={overview.data?.bioreactorsFault ? `${overview.data.bioreactorsFault} fault` : 'healthy'}
          tone={overview.data?.bioreactorsFault ? 'red' : 'green'}
        />
        <StatCard label="Active Runs" value={overview.data?.activeFermentationRuns ?? '—'} tone="blue" />
        <StatCard label="Batches In Progress" value={overview.data?.batchesInProgress ?? '—'} tone="amber" />
        <StatCard
          label="Quality Pass Rate"
          value={fmtPercent(overview.data?.qualityPassRate)}
          tone={(overview.data?.qualityPassRate ?? 100) >= 95 ? 'green' : 'amber'}
        />
        <StatCard
          label="Open Deviations"
          value={overview.data?.openDeviations ?? '—'}
          tone={(overview.data?.openDeviations ?? 0) > 0 ? 'red' : 'green'}
        />
        <StatCard label="Contamination Alerts" value={overview.data?.contaminationAlerts ?? '—'} tone="red" />
        <StatCard label="Low Stock Materials" value={overview.data?.lowStockMaterials ?? '—'} tone="amber" />
        <StatCard label="Equipment Degraded/Fault" value={overview.data?.equipmentDegraded ?? '—'} tone="amber" />
        <StatCard label="Anomaly Readings" value={overview.data?.anomalyReadings ?? '—'} tone="amber" />
        <StatCard
          label="AI Service"
          value={aiHealth.data?.healthy ? 'Online' : 'Offline'}
          tone={aiHealth.data?.healthy ? 'green' : 'red'}
        />
      </div>

      <div className="mt-6 grid gap-4 xl:grid-cols-3">
        <Card className="p-4 xl:col-span-2">
          <p className="mb-3 text-sm font-semibold text-slate-700">Production trend (14 days)</p>
          {trend.loading ? (
            <Spinner />
          ) : (
            <ResponsiveContainer width="100%" height={280}>
              <AreaChart data={trend.data ?? []}>
                <defs>
                  <linearGradient id="yield" x1="0" y1="0" x2="0" y2="1">
                    <stop offset="5%" stopColor="#2f8169" stopOpacity={0.4} />
                    <stop offset="95%" stopColor="#2f8169" stopOpacity={0} />
                  </linearGradient>
                </defs>
                <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                <XAxis dataKey="date" tick={{ fontSize: 11 }} />
                <YAxis tick={{ fontSize: 11 }} />
                <Tooltip />
                <Area type="monotone" dataKey="averageYieldPercent" stroke="#2f8169" fill="url(#yield)" name="Avg Yield %" />
              </AreaChart>
            </ResponsiveContainer>
          )}
        </Card>

        <Card className="p-4">
          <p className="mb-3 text-sm font-semibold text-slate-700">Key performance indicators</p>
          {kpis.loading ? (
            <Spinner />
          ) : (
            <div className="space-y-3">
              <Kpi label="Batch success rate" value={fmtPercent(kpis.data?.batchSuccessRate)} />
              <Kpi label="Quality pass rate" value={fmtPercent(kpis.data?.qualityPassRate)} />
              <Kpi label="Open deviations / bioreactor" value={fmtNum(kpis.data?.meanOpenDeviationsPerBioreactor, 2)} />
              <Kpi label="Readings (24h)" value={fmtNum(kpis.data?.readingsLast24h, 0)} />
              <Kpi label="Anomaly readings" value={fmtNum(kpis.data?.anomalyReadings, 0)} />
            </div>
          )}
          <div className="mt-4 flex flex-wrap gap-2 text-sm">
            <Link className="btn-primary" to="/ai">
              Open AI Insights
            </Link>
            <Link className="btn-secondary" to="/telemetry">
              Telemetry
            </Link>
          </div>
        </Card>
      </div>

      <div className="mt-6 grid gap-4 xl:grid-cols-2">
        <Card className="p-4">
          <p className="mb-3 text-sm font-semibold text-slate-700">Batches started vs completed</p>
          {trend.loading ? (
            <Spinner />
          ) : (
            <ResponsiveContainer width="100%" height={240}>
              <BarChart data={trend.data ?? []}>
                <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                <XAxis dataKey="date" tick={{ fontSize: 11 }} />
                <YAxis tick={{ fontSize: 11 }} allowDecimals={false} />
                <Tooltip />
                <Bar dataKey="batchesStarted" fill="#7dbca8" name="Started" />
                <Bar dataKey="batchesCompleted" fill="#2f8169" name="Completed" />
                <Bar dataKey="batchesRejected" fill="#e11d48" name="Rejected" />
              </BarChart>
            </ResponsiveContainer>
          )}
        </Card>
        <Card className="p-4">
          <p className="mb-3 text-sm font-semibold text-slate-700">Quality pass rate trend</p>
          {trend.loading ? (
            <Spinner />
          ) : (
            <ResponsiveContainer width="100%" height={240}>
              <AreaChart data={trend.data ?? []}>
                <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                <XAxis dataKey="date" tick={{ fontSize: 11 }} />
                <YAxis tick={{ fontSize: 11 }} domain={[0, 100]} />
                <Tooltip />
                <Area type="monotone" dataKey="averageYieldPercent" stroke="#216853" fill="#d5ebe3" name="Yield %" />
              </AreaChart>
            </ResponsiveContainer>
          )}
        </Card>
      </div>
    </div>
  );
}

function Kpi({ label, value }: { label: string; value: string }) {
  return (
    <div className="flex items-center justify-between border-b border-slate-100 pb-2 text-sm">
      <span className="text-slate-500">{label}</span>
      <span className="font-semibold text-slate-800">{value}</span>
    </div>
  );
}
