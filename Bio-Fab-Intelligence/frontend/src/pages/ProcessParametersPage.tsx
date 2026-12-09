import { useEffect, useState } from 'react';
import { Plus } from 'lucide-react';
import { useApi } from '../lib/hooks';
import { get, getErrorMessage, post } from '../lib/api';
import { useAuth } from '../context/AuthContext';
import type { FermentationRun, PageResponse, ParameterType, ProcessParameter } from '../lib/types';
import { Card, ErrorBanner, Modal, PageHeader, Spinner } from '../components/ui';
import { fmtNum, relId } from '../lib/format';

const paramTypes: ParameterType[] = [
  'TEMPERATURE',
  'PH',
  'DISSOLVED_OXYGEN',
  'AGITATION_SPEED',
  'PRESSURE',
  'FOAM_LEVEL',
  'NUTRIENT_FEED_RATE',
];

interface Analytics {
  [key: string]: { count: number; min?: number; max?: number; avg?: number; unit?: string };
}

export default function ProcessParametersPage() {
  const { hasRole } = useAuth();
  const runs = useApi<PageResponse<FermentationRun>>('/fermentation', { page: 0, size: 100 });
  const [runId, setRunId] = useState('');
  const params = useApi<ProcessParameter[]>(runId ? '/process-parameters' : null, runId ? { fermentationRunId: runId } : undefined);
  const [analytics, setAnalytics] = useState<Analytics | null>(null);
  const [modal, setModal] = useState(false);
  const [busy, setBusy] = useState(false);
  const [err, setErr] = useState<string | null>(null);
  const [form, setForm] = useState({
    parameterType: 'TEMPERATURE' as ParameterType,
    label: '',
    targetValue: '',
    minValue: '',
    maxValue: '',
    unit: '',
    controlMode: 'AUTOMATIC',
  });
  const canEdit = hasRole('ADMIN', 'MANAGER', 'OPERATOR');

  useEffect(() => {
    setAnalytics(null);
  }, [runId]);

  const selectedRun = runs.data?.content.find((r) => r.id === Number(runId));

  const loadAnalytics = async () => {
    const bioreactorId = relId(selectedRun?.bioreactor);
    if (!bioreactorId) {
      setAnalytics(null);
      return;
    }
    try {
      const res = await get<Analytics>(`/process-parameters/analytics/${bioreactorId}`, { hours: 24 });
      setAnalytics(res);
    } catch (e) {
      alert(getErrorMessage(e));
    }
  };

  const save = async () => {
    setBusy(true);
    setErr(null);
    const num = (v: string) => (v === '' ? null : Number(v));
    try {
      await post('/process-parameters', {
        fermentationRunId: Number(runId),
        parameterType: form.parameterType,
        label: form.label,
        targetValue: num(form.targetValue),
        minValue: num(form.minValue),
        maxValue: num(form.maxValue),
        unit: form.unit,
        controlMode: form.controlMode,
      });
      setModal(false);
      await params.reload();
    } catch (e) {
      setErr(getErrorMessage(e));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div>
      <PageHeader
        title="Process Parameters"
        subtitle="Setpoints and control ranges per fermentation run, with recent bioreactor analytics."
        actions={
          canEdit && runId && (
            <button className="btn-primary" onClick={() => { setErr(null); setModal(true); }}>
              <Plus className="h-4 w-4" /> Add parameter
            </button>
          )
        }
      />

      <div className="mb-4 flex flex-wrap items-end gap-3">
        <div>
          <label className="label">Fermentation run</label>
          <select className="input w-72" value={runId} onChange={(e) => setRunId(e.target.value)}>
            <option value="">Select a run…</option>
            {runs.data?.content.map((r) => (
              <option key={r.id} value={r.id}>
                {r.runCode} ({r.status})
              </option>
            ))}
          </select>
        </div>
        <button className="btn-secondary" disabled={!runId} onClick={loadAnalytics}>
          Load 24h analytics
        </button>
      </div>

      {params.error && <ErrorBanner message={params.error} />}

      <div className="grid gap-4 xl:grid-cols-3">
        <Card className="overflow-hidden xl:col-span-2">
          <div className="border-b border-slate-200 px-4 py-3 text-sm font-semibold text-slate-700">Configured parameters</div>
          {!runId ? (
            <div className="p-6 text-sm text-slate-500">Select a fermentation run to view parameters.</div>
          ) : params.loading ? (
            <Spinner />
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full">
                <thead className="bg-slate-50">
                  <tr>
                    <th className="th">Parameter</th>
                    <th className="th">Target</th>
                    <th className="th">Min</th>
                    <th className="th">Max</th>
                    <th className="th">Unit</th>
                    <th className="th">Control</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {params.data?.map((p) => (
                    <tr key={p.id}>
                      <td className="td font-medium">{p.label || p.parameterType}</td>
                      <td className="td">{fmtNum(p.targetValue, 2)}</td>
                      <td className="td">{fmtNum(p.minValue, 2)}</td>
                      <td className="td">{fmtNum(p.maxValue, 2)}</td>
                      <td className="td">{p.unit || '—'}</td>
                      <td className="td text-xs">{p.controlMode || '—'}</td>
                    </tr>
                  ))}
                  {params.data?.length === 0 && (
                    <tr>
                      <td className="td text-slate-500" colSpan={6}>
                        No parameters configured for this run.
                      </td>
                    </tr>
                  )}
                </tbody>
              </table>
            </div>
          )}
        </Card>

        <Card className="p-4">
          <p className="mb-3 text-sm font-semibold text-slate-700">Bioreactor analytics (24h)</p>
          {!analytics ? (
            <p className="text-sm text-slate-500">Select a run and load analytics to see min/avg/max per parameter from telemetry.</p>
          ) : (
            <div className="space-y-2">
              {Object.entries(analytics).length === 0 && <p className="text-sm text-slate-500">No telemetry readings in the last 24h.</p>}
              {Object.entries(analytics).map(([type, s]) => (
                <div key={type} className="rounded-lg bg-slate-50 px-3 py-2">
                  <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">{type}</p>
                  <p className="text-sm text-slate-700">
                    avg {fmtNum(s.avg, 2)} {s.unit ?? ''} · min {fmtNum(s.min, 2)} · max {fmtNum(s.max, 2)} ({s.count})
                  </p>
                </div>
              ))}
            </div>
          )}
        </Card>
      </div>

      <Modal
        open={modal}
        title="Add process parameter"
        onClose={() => setModal(false)}
        footer={
          <>
            <button className="btn-secondary" onClick={() => setModal(false)}>Cancel</button>
            <button className="btn-primary" disabled={busy} onClick={save}>{busy ? 'Saving…' : 'Save'}</button>
          </>
        }
      >
        {err && <ErrorBanner message={err} />}
        <div className="grid grid-cols-2 gap-3">
          <div>
            <label className="label">Parameter type</label>
            <select
              className="input"
              value={form.parameterType}
              onChange={(e) => setForm({ ...form, parameterType: e.target.value as ParameterType })}
            >
              {paramTypes.map((t) => (
                <option key={t}>{t}</option>
              ))}
            </select>
          </div>
          <F label="Label" value={form.label} onChange={(v) => setForm({ ...form, label: v })} />
          <F label="Target" type="number" value={form.targetValue} onChange={(v) => setForm({ ...form, targetValue: v })} />
          <F label="Min" type="number" value={form.minValue} onChange={(v) => setForm({ ...form, minValue: v })} />
          <F label="Max" type="number" value={form.maxValue} onChange={(v) => setForm({ ...form, maxValue: v })} />
          <F label="Unit" value={form.unit} onChange={(v) => setForm({ ...form, unit: v })} />
          <div>
            <label className="label">Control mode</label>
            <select className="input" value={form.controlMode} onChange={(e) => setForm({ ...form, controlMode: e.target.value })}>
              {['AUTOMATIC', 'MANUAL', 'CASCADE', 'OFF'].map((m) => (
                <option key={m}>{m}</option>
              ))}
            </select>
          </div>
        </div>
      </Modal>
    </div>
  );
}

function F({ label, value, onChange, type = 'text' }: { label: string; value: string; onChange: (v: string) => void; type?: string }) {
  return (
    <div>
      <label className="label">{label}</label>
      <input className="input" type={type} value={value} onChange={(e) => onChange(e.target.value)} />
    </div>
  );
}
