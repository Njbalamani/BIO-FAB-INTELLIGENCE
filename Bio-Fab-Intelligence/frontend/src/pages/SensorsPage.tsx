import { useState } from 'react';
import { Plus, Trash2 } from 'lucide-react';
import { useApi } from '../lib/hooks';
import { del, getErrorMessage, post } from '../lib/api';
import { useAuth } from '../context/AuthContext';
import type { Bioreactor, ParameterType, ProcessSensor } from '../lib/types';
import { Badge, Card, ErrorBanner, Modal, PageHeader, Spinner, statusTone } from '../components/ui';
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

export default function SensorsPage() {
  const { hasRole } = useAuth();
  const bioreactors = useApi<Bioreactor[]>('/bioreactors');
  const [filter, setFilter] = useState('');
  const { data, loading, error, reload } = useApi<ProcessSensor[]>('/sensors', filter ? { bioreactorId: filter } : undefined);
  const [modal, setModal] = useState(false);
  const [form, setForm] = useState({
    sensorTag: '',
    name: '',
    bioreactorId: '',
    parameterType: 'TEMPERATURE' as ParameterType,
    unit: '',
    minValue: '',
    maxValue: '',
    mqttTopic: '',
  });
  const [busy, setBusy] = useState(false);
  const [err, setErr] = useState<string | null>(null);
  const canCreate = hasRole('ADMIN', 'MANAGER');
  const canDelete = hasRole('ADMIN');

  const save = async () => {
    setBusy(true);
    setErr(null);
    const num = (v: string) => (v === '' ? null : Number(v));
    try {
      await post('/sensors', {
        sensorTag: form.sensorTag || null,
        name: form.name || null,
        bioreactorId: Number(form.bioreactorId),
        parameterType: form.parameterType,
        unit: form.unit,
        minValue: num(form.minValue),
        maxValue: num(form.maxValue),
        mqttTopic: form.mqttTopic || null,
      });
      setModal(false);
      await reload();
    } catch (e) {
      setErr(getErrorMessage(e));
    } finally {
      setBusy(false);
    }
  };

  const remove = async (s: ProcessSensor) => {
    if (!confirm(`Delete sensor ${s.sensorTag}?`)) return;
    try {
      await del(`/sensors/${s.id}`);
      await reload();
    } catch (e) {
      alert(getErrorMessage(e));
    }
  };

  const bioName = (id: number | null) => bioreactors.data?.find((b) => b.id === id)?.name ?? (id ? `#${id}` : '—');

  return (
    <div>
      <PageHeader
        title="Process Sensors"
        subtitle="Sensor registry and MQTT topic mapping for telemetry ingestion."
        actions={
          canCreate && (
            <button className="btn-primary" onClick={() => { setForm({ ...form, bioreactorId: bioreactors.data?.[0]?.id?.toString() ?? '' }); setErr(null); setModal(true); }}>
              <Plus className="h-4 w-4" /> Register sensor
            </button>
          )
        }
      />
      {error && <ErrorBanner message={error} />}
      <div className="mb-4">
        <select className="input w-64" value={filter} onChange={(e) => setFilter(e.target.value)}>
          <option value="">All bioreactors</option>
          {bioreactors.data?.map((b) => (
            <option key={b.id} value={b.id}>
              {b.name}
            </option>
          ))}
        </select>
      </div>
      <Card className="overflow-hidden">
        {loading ? (
          <Spinner />
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full">
              <thead className="bg-slate-50">
                <tr>
                  <th className="th">Sensor tag</th>
                  <th className="th">Name</th>
                  <th className="th">Bioreactor</th>
                  <th className="th">Parameter</th>
                  <th className="th">Range</th>
                  <th className="th">Status</th>
                  <th className="th">MQTT topic</th>
                  {canDelete && <th className="th text-right">Actions</th>}
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {data?.map((s) => (
                  <tr key={s.id}>
                    <td className="td font-mono text-xs">{s.sensorTag}</td>
                    <td className="td">{s.name}</td>
                    <td className="td">{bioName(relId(s.bioreactor))}</td>
                    <td className="td text-xs">{s.parameterType}</td>
                    <td className="td text-xs">
                      {fmtNum(s.minValue, 1)} – {fmtNum(s.maxValue, 1)} {s.unit ?? ''}
                    </td>
                    <td className="td"><Badge tone={statusTone(s.status)}>{s.status}</Badge></td>
                    <td className="td font-mono text-[11px] text-slate-500">{s.mqttTopic || '—'}</td>
                    {canDelete && (
                      <td className="td text-right">
                        <button className="rounded p-1.5 text-rose-500 hover:bg-rose-50" onClick={() => remove(s)}>
                          <Trash2 className="h-4 w-4" />
                        </button>
                      </td>
                    )}
                  </tr>
                ))}
                {data?.length === 0 && (
                  <tr>
                    <td className="td text-slate-500" colSpan={8}>
                      No sensors.
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        )}
      </Card>

      <Modal
        open={modal}
        title="Register sensor"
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
          <F label="Sensor tag (optional)" value={form.sensorTag} onChange={(v) => setForm({ ...form, sensorTag: v })} />
          <F label="Name (optional)" value={form.name} onChange={(v) => setForm({ ...form, name: v })} />
          <div>
            <label className="label">Bioreactor</label>
            <select className="input" value={form.bioreactorId} onChange={(e) => setForm({ ...form, bioreactorId: e.target.value })}>
              <option value="">Select…</option>
              {bioreactors.data?.map((b) => (
                <option key={b.id} value={b.id}>
                  {b.name}
                </option>
              ))}
            </select>
          </div>
          <div>
            <label className="label">Parameter type</label>
            <select className="input" value={form.parameterType} onChange={(e) => setForm({ ...form, parameterType: e.target.value as ParameterType })}>
              {paramTypes.map((t) => (
                <option key={t}>{t}</option>
              ))}
            </select>
          </div>
          <F label="Unit" value={form.unit} onChange={(v) => setForm({ ...form, unit: v })} />
          <F label="MQTT topic (optional)" value={form.mqttTopic} onChange={(v) => setForm({ ...form, mqttTopic: v })} />
          <F label="Min value" type="number" value={form.minValue} onChange={(v) => setForm({ ...form, minValue: v })} />
          <F label="Max value" type="number" value={form.maxValue} onChange={(v) => setForm({ ...form, maxValue: v })} />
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
