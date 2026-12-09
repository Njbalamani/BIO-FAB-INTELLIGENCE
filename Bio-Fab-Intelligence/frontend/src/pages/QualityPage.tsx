import { useState } from 'react';
import { Plus } from 'lucide-react';
import { useApi } from '../lib/hooks';
import { getErrorMessage, post } from '../lib/api';
import { useAuth } from '../context/AuthContext';
import type { PageResponse, ProductionBatch, QualityMeasurement, QualityStatus } from '../lib/types';
import { Badge, Card, ErrorBanner, Modal, PageHeader, Spinner, StatCard, statusTone } from '../components/ui';
import { fmtDate, fmtNum, fmtPercent, relId } from '../lib/format';

const empty = {
  productionBatchId: '',
  parameter: '',
  measuredValue: '',
  targetValue: '',
  lowerLimit: '',
  upperLimit: '',
  unit: '',
  notes: '',
};

export default function QualityPage() {
  const { hasRole } = useAuth();
  const [statusFilter, setStatusFilter] = useState('');
  const summary = useApi<{ total: number; pass: number; fail: number; warning: number; passRate: number }>('/quality/summary');
  const { data, loading, error, reload } = useApi<QualityMeasurement[]>('/quality', statusFilter ? { status: statusFilter } : undefined);
  const batches = useApi<PageResponse<ProductionBatch>>('/batches', { page: 0, size: 100 });
  const [modal, setModal] = useState(false);
  const [form, setForm] = useState<Record<string, string>>({ ...empty });
  const [busy, setBusy] = useState(false);
  const [err, setErr] = useState<string | null>(null);
  const canEdit = hasRole('ADMIN', 'MANAGER', 'OPERATOR', 'ANALYST');

  const save = async () => {
    setBusy(true);
    setErr(null);
    const num = (v: string) => (v === '' ? null : Number(v));
    try {
      await post('/quality', {
        productionBatchId: form.productionBatchId ? Number(form.productionBatchId) : null,
        parameter: form.parameter,
        measuredValue: num(form.measuredValue),
        targetValue: num(form.targetValue),
        lowerLimit: num(form.lowerLimit),
        upperLimit: num(form.upperLimit),
        unit: form.unit,
        notes: form.notes,
      });
      setModal(false);
      await reload();
      await summary.reload();
    } catch (e) {
      setErr(getErrorMessage(e));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div>
      <PageHeader
        title="Quality Control"
        subtitle="Quality measurements with automatic pass/fail evaluation against specification limits."
        actions={
          canEdit && (
            <button className="btn-primary" onClick={() => { setForm({ ...empty }); setErr(null); setModal(true); }}>
              <Plus className="h-4 w-4" /> Record measurement
            </button>
          )
        }
      />
      {error && <ErrorBanner message={error} />}

      <div className="mb-4 grid grid-cols-2 gap-4 md:grid-cols-5">
        <StatCard label="Total" value={summary.data?.total ?? '—'} />
        <StatCard label="Pass" value={summary.data?.pass ?? '—'} tone="green" />
        <StatCard label="Fail" value={summary.data?.fail ?? '—'} tone="red" />
        <StatCard label="Warning" value={summary.data?.warning ?? '—'} tone="amber" />
        <StatCard label="Pass rate" value={fmtPercent(summary.data?.passRate)} tone="green" />
      </div>

      <div className="mb-4">
        <select className="input w-52" value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)}>
          <option value="">All statuses</option>
          <option value="PASS">PASS</option>
          <option value="FAIL">FAIL</option>
          <option value="WARNING">WARNING</option>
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
                  <th className="th">Parameter</th>
                  <th className="th">Batch</th>
                  <th className="th">Measured</th>
                  <th className="th">Target</th>
                  <th className="th">Limits</th>
                  <th className="th">Status</th>
                  <th className="th">Measured at</th>
                  <th className="th">By</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {data?.map((q) => (
                  <tr key={q.id}>
                    <td className="td font-medium">{q.parameter}</td>
                    <td className="td font-mono text-xs">{relId(q.productionBatch) ? `#${relId(q.productionBatch)}` : '—'}</td>
                    <td className="td">{fmtNum(q.measuredValue, 3)} {q.unit ?? ''}</td>
                    <td className="td">{fmtNum(q.targetValue, 2)}</td>
                    <td className="td text-xs">
                      {q.lowerLimit != null || q.upperLimit != null
                        ? `${fmtNum(q.lowerLimit, 2)} – ${fmtNum(q.upperLimit, 2)}`
                        : '—'}
                    </td>
                    <td className="td">
                      <Badge tone={statusTone(q.status as QualityStatus)}>{q.status}</Badge>
                    </td>
                    <td className="td text-xs">{fmtDate(q.measuredAt)}</td>
                    <td className="td text-xs">{q.measuredBy || '—'}</td>
                  </tr>
                ))}
                {data?.length === 0 && (
                  <tr>
                    <td className="td text-slate-500" colSpan={8}>
                      No quality measurements.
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
        title="Record quality measurement"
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
            <label className="label">Production batch</label>
            <select className="input" value={form.productionBatchId} onChange={(e) => setForm({ ...form, productionBatchId: e.target.value })}>
              <option value="">None</option>
              {batches.data?.content.map((b) => (
                <option key={b.id} value={b.id}>
                  {b.batchCode}
                </option>
              ))}
            </select>
          </div>
          <F label="Parameter" value={form.parameter} onChange={(v) => setForm({ ...form, parameter: v })} />
          <F label="Measured value" type="number" value={form.measuredValue} onChange={(v) => setForm({ ...form, measuredValue: v })} />
          <F label="Target value" type="number" value={form.targetValue} onChange={(v) => setForm({ ...form, targetValue: v })} />
          <F label="Lower limit" type="number" value={form.lowerLimit} onChange={(v) => setForm({ ...form, lowerLimit: v })} />
          <F label="Upper limit" type="number" value={form.upperLimit} onChange={(v) => setForm({ ...form, upperLimit: v })} />
          <F label="Unit" value={form.unit} onChange={(v) => setForm({ ...form, unit: v })} />
        </div>
        <div>
          <label className="label">Notes</label>
          <textarea className="input" rows={2} value={form.notes} onChange={(e) => setForm({ ...form, notes: e.target.value })} />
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
