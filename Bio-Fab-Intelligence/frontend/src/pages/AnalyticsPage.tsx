import { useState } from 'react';
import {
  Bar,
  BarChart,
  CartesianGrid,
  Legend,
  Line,
  LineChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import { useApi } from '../lib/hooks';
import type { Kpis, Overview, TrendPoint, YieldPrediction } from '../lib/types';
import { Card, ErrorBanner, PageHeader, Spinner, StatCard } from '../components/ui';
import { fmtDate, fmtNum, fmtPercent } from '../lib/format';

export default function AnalyticsPage() {
  const [days, setDays] = useState(30);
  const overview = useApi<Overview>('/analytics/overview');
  const kpis = useApi<Kpis>('/analytics/kpis');
  const trend = useApi<TrendPoint[]>('/analytics/production-trend', { days });
  const quality = useApi<{ total: number; pass: number; fail: number; warning: number; passRate: number }>(
    '/quality/summary'
  );
  const deviations = useApi<{ open: number; investigating: number; resolved: number; closed: number; total: number }>(
    '/deviations/summary'
  );
  const predictions = useApi<YieldPrediction[]>('/analytics/predictions');

  return (
    <div>
      <PageHeader
        title="Analytics"
        subtitle="Aggregated KPIs and trends computed from recorded production data."
        actions={
          <select className="input w-40" value={days} onChange={(e) => setDays(Number(e.target.value))}>
            <option value={7}>Last 7 days</option>
            <option value={14}>Last 14 days</option>
            <option value={30}>Last 30 days</option>
            <option value={90}>Last 90 days</option>
          </select>
        }
      />
      {overview.error && <ErrorBanner message={overview.error} />}

      <div className="grid grid-cols-2 gap-4 md:grid-cols-4">
        <StatCard label="Batch success rate" value={fmtPercent(kpis.data?.batchSuccessRate)} tone="green" />
        <StatCard label="Quality pass rate" value={fmtPercent(quality.data?.passRate ?? kpis.data?.qualityPassRate)} tone="green" />
        <StatCard label="Open deviations / bioreactor" value={fmtNum(kpis.data?.meanOpenDeviationsPerBioreactor, 2)} />
        <StatCard label="Anomaly readings" value={fmtNum(kpis.data?.anomalyReadings, 0)} tone="amber" />
      </div>

      <div className="mt-6 grid gap-4 xl:grid-cols-2">
        <Card className="p-4">
          <p className="mb-3 text-sm font-semibold text-slate-700">Output & yield trend</p>
          {trend.loading ? (
            <Spinner />
          ) : (
            <ResponsiveContainer width="100%" height={300}>
              <LineChart data={trend.data ?? []}>
                <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                <XAxis dataKey="date" tick={{ fontSize: 11 }} />
                <YAxis yAxisId="left" tick={{ fontSize: 11 }} />
                <YAxis yAxisId="right" orientation="right" tick={{ fontSize: 11 }} />
                <Tooltip />
                <Legend />
                <Line yAxisId="left" type="monotone" dataKey="totalOutput" stroke="#2f8169" name="Total Output" dot={false} />
                <Line yAxisId="right" type="monotone" dataKey="averageYieldPercent" stroke="#7c3aed" name="Avg Yield %" dot={false} />
              </LineChart>
            </ResponsiveContainer>
          )}
        </Card>

        <Card className="p-4">
          <p className="mb-3 text-sm font-semibold text-slate-700">Batch outcome distribution</p>
          {trend.loading ? (
            <Spinner />
          ) : (
            <ResponsiveContainer width="100%" height={300}>
              <BarChart data={trend.data ?? []}>
                <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                <XAxis dataKey="date" tick={{ fontSize: 11 }} />
                <YAxis tick={{ fontSize: 11 }} allowDecimals={false} />
                <Tooltip />
                <Legend />
                <Bar dataKey="batchesStarted" fill="#aed8c9" name="Started" />
                <Bar dataKey="batchesCompleted" fill="#2f8169" name="Completed" />
                <Bar dataKey="batchesRejected" fill="#e11d48" name="Rejected" />
              </BarChart>
            </ResponsiveContainer>
          )}
        </Card>
      </div>

      <div className="mt-6 grid gap-4 md:grid-cols-2">
        <Card className="p-4">
          <p className="mb-3 text-sm font-semibold text-slate-700">Quality summary</p>
          {quality.loading ? (
            <Spinner />
          ) : (
            <dl className="grid grid-cols-2 gap-3 text-sm">
              <Field label="Total measurements" value={quality.data?.total ?? 0} />
              <Field label="Pass rate" value={fmtPercent(quality.data?.passRate)} />
              <Field label="Pass" value={quality.data?.pass ?? 0} />
              <Field label="Fail" value={quality.data?.fail ?? 0} />
              <Field label="Warning" value={quality.data?.warning ?? 0} />
            </dl>
          )}
        </Card>
        <Card className="p-4">
          <p className="mb-3 text-sm font-semibold text-slate-700">Deviation summary</p>
          {deviations.loading ? (
            <Spinner />
          ) : (
            <dl className="grid grid-cols-2 gap-3 text-sm">
              <Field label="Open" value={deviations.data?.open ?? 0} />
              <Field label="Investigating" value={deviations.data?.investigating ?? 0} />
              <Field label="Resolved" value={deviations.data?.resolved ?? 0} />
              <Field label="Closed" value={deviations.data?.closed ?? 0} />
              <Field label="Total" value={deviations.data?.total ?? 0} />
            </dl>
          )}
        </Card>
      </div>

      <Card className="mt-6 overflow-hidden">
        <div className="border-b border-slate-200 px-4 py-3">
          <p className="text-sm font-semibold text-slate-700">Recent yield predictions</p>
        </div>
        {predictions.loading ? (
          <Spinner />
        ) : (predictions.data?.length ?? 0) === 0 ? (
          <div className="p-6 text-sm text-slate-500">
            No predictions yet. Generate one from the AI Insights page.
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full">
              <thead className="bg-slate-50">
                <tr>
                  <th className="th">Predicted at</th>
                  <th className="th">Yield</th>
                  <th className="th">Yield %</th>
                  <th className="th">Range</th>
                  <th className="th">Horizon</th>
                  <th className="th">Model</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {predictions.data?.map((p) => (
                  <tr key={p.id}>
                    <td className="td">{fmtDate(p.predictedAt)}</td>
                    <td className="td font-semibold">{fmtNum(p.predictedYield, 2)}</td>
                    <td className="td">{fmtPercent(p.predictedYieldPercent)}</td>
                    <td className="td">
                      {fmtNum(p.confidenceLower, 1)} – {fmtNum(p.confidenceUpper, 1)}
                    </td>
                    <td className="td">{fmtNum(p.horizonHours, 0)}h</td>
                    <td className="td text-xs text-slate-500">
                      {p.modelName} {p.modelVersion}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </Card>
    </div>
  );
}

function Field({ label, value }: { label: string; value: React.ReactNode }) {
  return (
    <div>
      <dt className="text-xs text-slate-500">{label}</dt>
      <dd className="font-semibold text-slate-800">{value}</dd>
    </div>
  );
}
