import { useEffect, useState } from 'react';
import { BrainCircuit } from 'lucide-react';
import { useApi } from '../lib/hooks';
import { getErrorMessage, post } from '../lib/api';
import type { BatchStatus, FermentationStatus, ProductionBatch, FermentationRun } from '../lib/types';
import { Card, ErrorBanner, PageHeader } from '../components/ui';

type Json = Record<string, unknown>;

const tabs = ['Yield', 'Fermentation', 'Quality', 'Equipment', 'Anomalies'] as const;
type Tab = (typeof tabs)[number];

export default function AiInsightsPage() {
  const [tab, setTab] = useState<Tab>('Yield');
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [result, setResult] = useState<Json | null>(null);
  const health = useApi<{ healthy: boolean; service: string }>('/analytics/ai-health');

  const batches = useApi<{ content: ProductionBatch[] }>('/batches', { page: 0, size: 100 });
  const runs = useApi<{ content: FermentationRun[] }>('/fermentation', { page: 0, size: 100 });

  const [yieldForm, setYieldForm] = useState({ batch_id: '', horizon_hours: '24' });
  const [fermForm, setFermForm] = useState({
    temperature: '37',
    ph: '7.0',
    dissolved_oxygen: '40',
    agitation_speed: '250',
    glucose_concentration: '12',
    elapsed_hours: '24',
  });
  const [qualityForm, setQualityForm] = useState({
    ph: '7.0',
    temperature: '37',
    titer: '8.5',
    purity_percent: '98.5',
    moisture_percent: '3.1',
  });
  const [equipmentForm, setEquipmentForm] = useState({
    operating_hours: '4200',
    vibration_level: '2.1',
    temperature: '55',
    last_maintenance_days: '40',
  });
  const [anomalyForm, setAnomalyForm] = useState({
    temperature: '37',
    ph: '7.0',
    dissolved_oxygen: '40',
    agitation_speed: '250',
    pressure: '1.2',
  });

  useEffect(() => {
    setResult(null);
    setError(null);
  }, [tab]);

  const run = async (path: string, payload: Json) => {
    setBusy(true);
    setError(null);
    setResult(null);
    try {
      const res = await post<Json>(path, payload);
      setResult(res);
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  const num = (v: string): number | undefined => (v.trim() === '' ? undefined : Number(v));
  const numForm = (form: Record<string, string>): Json =>
    Object.fromEntries(Object.entries(form).map(([k, v]) => [k, num(v)]));

  return (
    <div>
      <PageHeader
        title="AI Insights"
        subtitle="Model estimates served by the FastAPI ML service. All outputs are experimental estimates on synthetic data — not validated predictions."
        actions={
          <span
            className={`rounded-full px-3 py-1 text-xs font-semibold ${
              health.data?.healthy ? 'bg-emerald-100 text-emerald-700' : 'bg-rose-100 text-rose-700'
            }`}
          >
            AI service: {health.data?.healthy ? 'online' : 'offline'}
          </span>
        }
      />
      {!health.data?.healthy && (
        <ErrorBanner message="The AI service is not reachable. Start the ai-service (uvicorn app.main:app) before requesting predictions. Requests will return a clear 'unavailable' status rather than fabricated results." />
      )}

      <div className="mb-4 flex flex-wrap gap-2">
        {tabs.map((t) => (
          <button
            key={t}
            onClick={() => setTab(t)}
            className={t === tab ? 'btn-primary' : 'btn-secondary'}
          >
            {t}
          </button>
        ))}
      </div>

      {error && <ErrorBanner message={error} onDismiss={() => setError(null)} />}

      <div className="grid gap-4 xl:grid-cols-2">
        <Card className="p-4">
          {tab === 'Yield' && (
            <div className="space-y-3">
              <Section title="Yield estimation" hint="Estimates expected batch yield from batch & fermentation context." />
              <div>
                <label className="label">Batch</label>
                <select
                  className="input"
                  value={yieldForm.batch_id}
                  onChange={(e) => setYieldForm({ ...yieldForm, batch_id: e.target.value })}
                >
                  <option value="">Select batch…</option>
                  {batches.data?.content.map((b) => (
                    <option key={b.id} value={b.id}>
                      {b.batchCode} ({b.status})
                    </option>
                  ))}
                </select>
              </div>
              <div>
                <label className="label">Horizon (hours)</label>
                <input
                  className="input"
                  type="number"
                  value={yieldForm.horizon_hours}
                  onChange={(e) => setYieldForm({ ...yieldForm, horizon_hours: e.target.value })}
                />
              </div>
              <button
                className="btn-primary"
                disabled={busy || !yieldForm.batch_id}
                onClick={() => run('/ai/yield/estimate', { batch_id: Number(yieldForm.batch_id), horizon_hours: num(yieldForm.horizon_hours) })}
              >
                {busy ? 'Estimating…' : 'Estimate yield'}
              </button>
            </div>
          )}

          {tab === 'Fermentation' && (
            <div className="space-y-3">
              <Section title="Fermentation outcome prediction" hint="Predicts final biomass/product outcome from current process conditions." />
              <div className="grid grid-cols-2 gap-3">
                {Object.entries(fermForm).map(([k, v]) => (
                  <div key={k}>
                    <label className="label">{k.replace(/_/g, ' ')}</label>
                    <input
                      className="input"
                      type="number"
                      value={v}
                      onChange={(e) => setFermForm({ ...fermForm, [k]: e.target.value })}
                    />
                  </div>
                ))}
              </div>
              <button className="btn-primary" disabled={busy} onClick={() => run('/ai/fermentation/predict', numForm(fermForm))}>
                {busy ? 'Predicting…' : 'Predict fermentation'}
              </button>
            </div>
          )}

          {tab === 'Quality' && (
            <div className="space-y-3">
              <Section title="Quality analysis" hint="Classifies likely quality outcome and highlights contributing factors." />
              <div className="grid grid-cols-2 gap-3">
                {Object.entries(qualityForm).map(([k, v]) => (
                  <div key={k}>
                    <label className="label">{k.replace(/_/g, ' ')}</label>
                    <input
                      className="input"
                      type="number"
                      value={v}
                      onChange={(e) => setQualityForm({ ...qualityForm, [k]: e.target.value })}
                    />
                  </div>
                ))}
              </div>
              <button className="btn-primary" disabled={busy} onClick={() => run('/ai/quality/analyze', numForm(qualityForm))}>
                {busy ? 'Analyzing…' : 'Analyze quality'}
              </button>
            </div>
          )}

          {tab === 'Equipment' && (
            <div className="space-y-3">
              <Section title="Equipment failure risk" hint="Estimates maintenance risk from operating signals." />
              <div className="grid grid-cols-2 gap-3">
                {Object.entries(equipmentForm).map(([k, v]) => (
                  <div key={k}>
                    <label className="label">{k.replace(/_/g, ' ')}</label>
                    <input
                      className="input"
                      type="number"
                      value={v}
                      onChange={(e) => setEquipmentForm({ ...equipmentForm, [k]: e.target.value })}
                    />
                  </div>
                ))}
              </div>
              <button className="btn-primary" disabled={busy} onClick={() => run('/ai/equipment/predict', numForm(equipmentForm))}>
                {busy ? 'Predicting…' : 'Predict equipment risk'}
              </button>
            </div>
          )}

          {tab === 'Anomalies' && (
            <div className="space-y-3">
              <Section title="Process anomaly detection" hint="Scores a process snapshot for anomalous behavior using an isolation model." />
              <div className="grid grid-cols-2 gap-3">
                {Object.entries(anomalyForm).map(([k, v]) => (
                  <div key={k}>
                    <label className="label">{k.replace(/_/g, ' ')}</label>
                    <input
                      className="input"
                      type="number"
                      value={v}
                      onChange={(e) => setAnomalyForm({ ...anomalyForm, [k]: e.target.value })}
                    />
                  </div>
                ))}
              </div>
              <button className="btn-primary" disabled={busy} onClick={() => run('/ai/deviations/detect', numForm(anomalyForm))}>
                {busy ? 'Detecting…' : 'Detect anomalies'}
              </button>
            </div>
          )}
        </Card>

        <Card className="p-4">
          <div className="mb-2 flex items-center gap-2">
            <BrainCircuit className="h-4 w-4 text-brand-600" />
            <p className="text-sm font-semibold text-slate-700">Model response</p>
          </div>
          {busy && <p className="text-sm text-slate-500">Calling AI service…</p>}
          {!busy && !result && (
            <p className="text-sm text-slate-500">
              Choose a model and submit inputs. Results, including explanations/SHAP where available, appear here. If the
              service is offline you will see an explicit “unavailable” status.
            </p>
          )}
          {result && (
            <>
              <ResultSummary result={result} />
              <pre className="mt-3 max-h-[420px] overflow-auto rounded-lg bg-slate-900 p-3 text-xs text-slate-100">
                {JSON.stringify(result, null, 2)}
              </pre>
            </>
          )}
        </Card>
      </div>
    </div>
  );
}

function Section({ title, hint }: { title: string; hint: string }) {
  return (
    <div>
      <p className="text-sm font-semibold text-slate-700">{title}</p>
      <p className="mb-2 text-xs text-slate-500">{hint}</p>
    </div>
  );
}

function ResultSummary({ result }: { result: Json }) {
  if (result.status === 'unavailable') {
    return (
      <div className="rounded-lg border border-amber-200 bg-amber-50 px-3 py-2 text-sm text-amber-800">
        AI service unavailable: {String(result.message ?? '')}
      </div>
    );
  }
  const entries = Object.entries(result).filter(
    ([, v]) => typeof v === 'number' || typeof v === 'string' || typeof v === 'boolean'
  );
  return (
    <div className="grid grid-cols-2 gap-2">
      {entries.map(([k, v]) => (
        <div key={k} className="rounded-lg bg-slate-50 px-2 py-1.5">
          <p className="text-[10px] uppercase tracking-wide text-slate-500">{k.replace(/_/g, ' ')}</p>
          <p className="text-sm font-semibold text-slate-800">{String(v)}</p>
        </div>
      ))}
    </div>
  );
}
