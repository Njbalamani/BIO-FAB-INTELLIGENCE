import { useState } from 'react';
import { Eye, Plus } from 'lucide-react';
import { useApi } from '../lib/hooks';
import { get, getErrorMessage, patch, post } from '../lib/api';
import { useAuth } from '../context/AuthContext';
import type { FermentationRun, PageResponse, ProductionBatch } from '../lib/types';
import { Badge, Card, ErrorBanner, Modal, PageHeader, Pagination, Spinner, statusTone } from '../components/ui';
import { fmtDate, fmtNum, fmtPercent, relId } from '../lib/format';

const statuses = ['PLANNED', 'IN_PROGRESS', 'COMPLETED', 'RELEASED', 'REJECTED', 'ON_HOLD'];
const empty = {
  batchCode: '',
  fermentationRunId: '',
  status: 'PLANNED',
  productName: '',
  plannedQuantity: '',
  actualQuantity: '',
  unit: '',
  yieldPercent: '',
  notes: '',
};

export default function BatchesPage() {
  const { hasRole } = useAuth();
  const [page, setPage] = useState(0);
  const [statusFilter, setStatusFilter] = useState('');
  const { data, loading, error, reload } = useApi<PageResponse<ProductionBatch>>('/batches', {
    page,
    size: 20,
    ...(statusFilter ? { status: statusFilter } : {}),
  });
  const runs = useApi<PageResponse<FermentationRun>>('/fermentation', { page: 0, size: 100 });
  const [modal, setModal] = useState(false);
  const [form, setForm] = useState<Record<string, string>>({ ...empty });
  const [busy, setBusy] = useState(false);
  const [err, setErr] = useState<string | null>(null);
  const [trace, setTrace] = useState<Record<string, unknown> | null>(null);
  const canEdit = hasRole('ADMIN', 'MANAGER', 'OPERATOR');

  const save = async () => {
    setBusy(true);
    setErr(null);
    const payload = {
      ...form,
      fermentationRunId: form.fermentationRunId ? Number(form.fermentationRunId) : null,
      plannedQuantity: form.plannedQuantity === '' ? null : Number(form.plannedQuantity),
      actualQuantity: form.actualQuantity === '' ? null : Number(form.actualQuantity),
      yieldPercent: form.yieldPercent === '' ? null : Number(form.yieldPercent),
    };
    try {
      await post<ProductionBatch>('/batches', payload);
      setModal(false);
      await reload();
    } catch (e) {
      setErr(getErrorMessage(e));
    } finally {
      setBusy(false);
    }
  };

  const changeStatus = async (batch: ProductionBatch, status: string) => {
    try {
      await patch(`/batches/${batch.id}/status?status=${status}`);
      await reload();
    } catch (e) {
      alert(getErrorMessage(e));
    }
  };

  const openTrace = async (batch: ProductionBatch) => {
    try {
      const res = await get<Record<string, unknown>>(`/batches/${batch.id}/traceability`);
      setTrace(res);
    } catch (e) {
      alert(getErrorMessage(e));
    }
  };

  return (
    <div>
      <PageHeader
        title="Production Batches"
        subtitle="Downstream batches and release tracking."
        actions={
          canEdit && (
            <button className="btn-primary" onClick={() => { setForm({ ...empty }); setErr(null); setModal(true); }}>
              <Plus className="h-4 w-4" /> New batch
            </button>
          )
        }
      />
      {error && <ErrorBanner message={error} />}
      <div className="mb-4">
        <select className="input w-56" value={statusFilter} onChange={(e) => { setStatusFilter(e.target.value); setPage(0); }}>
          <option value="">All statuses</option>
          {statuses.map((s) => (
            <option key={s}>{s}</option>
          ))}
        </select>
      </div>
      <Card className="overflow-hidden">
        {loading ? (
          <Spinner />
        ) : (
          <>
            <div className="overflow-x-auto">
              <table className="w-full">
                <thead className="bg-slate-50">
                  <tr>
                    <th className="th">Batch</th>
                    <th className="th">Product</th>
                    <th className="th">Status</th>
                    <th className="th">Planned</th>
                    <th className="th">Actual</th>
                    <th className="th">Yield</th>
                    <th className="th">Completed</th>
                    <th className="th text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {data?.content.map((b) => (
                    <tr key={b.id}>
                      <td className="td font-mono text-xs">{b.batchCode}</td>
                      <td className="td">{b.productName || '—'}</td>
                      <td className="td">
                        <Badge tone={statusTone(b.status)}>{b.status}</Badge>
                      </td>
                      <td className="td">{fmtNum(b.plannedQuantity, 1)} {b.unit ?? ''}</td>
                      <td className="td">{fmtNum(b.actualQuantity, 1)}</td>
                      <td className="td">{fmtPercent(b.yieldPercent)}</td>
                      <td className="td text-xs">{fmtDate(b.completedAt)}</td>
                      <td className="td">
                        <div className="flex items-center justify-end gap-2">
                          {canEdit && (
                            <select
                              className="input w-32 py-1 text-xs"
                              value={b.status}
                              onChange={(e) => changeStatus(b, e.target.value)}
                            >
                              {statuses.map((s) => (
                                <option key={s}>{s}</option>
                              ))}
                            </select>
                          )}
                          <button className="rounded p-1.5 text-slate-500 hover:bg-slate-100" title="Traceability" onClick={() => openTrace(b)}>
                            <Eye className="h-4 w-4" />
                          </button>
                        </div>
                      </td>
                    </tr>
                  ))}
                  {data?.content.length === 0 && (
                    <tr>
                      <td className="td text-slate-500" colSpan={8}>
                        No batches.
                      </td>
                    </tr>
                  )}
                </tbody>
              </table>
            </div>
            <Pagination page={data?.page ?? 0} totalPages={data?.totalPages ?? 0} onChange={setPage} />
          </>
        )}
      </Card>

      <Modal
        open={modal}
        title="New production batch"
        onClose={() => setModal(false)}
        footer={
          <>
            <button className="btn-secondary" onClick={() => setModal(false)}>
              Cancel
            </button>
            <button className="btn-primary" disabled={busy} onClick={save}>
              {busy ? 'Creating…' : 'Create batch'}
            </button>
          </>
        }
      >
        {err && <ErrorBanner message={err} />}
        <div className="grid grid-cols-2 gap-3">
          <F label="Batch code" value={form.batchCode} onChange={(v) => setForm({ ...form, batchCode: v })} />
          <div>
            <label className="label">Fermentation run</label>
            <select className="input" value={form.fermentationRunId} onChange={(e) => setForm({ ...form, fermentationRunId: e.target.value })}>
              <option value="">None</option>
              {runs.data?.content.map((r) => (
                <option key={r.id} value={r.id}>
                  {r.runCode}
                </option>
              ))}
            </select>
          </div>
          <F label="Product name" value={form.productName} onChange={(v) => setForm({ ...form, productName: v })} />
          <F label="Unit" value={form.unit} onChange={(v) => setForm({ ...form, unit: v })} />
          <F label="Planned qty" type="number" value={form.plannedQuantity} onChange={(v) => setForm({ ...form, plannedQuantity: v })} />
          <F label="Actual qty" type="number" value={form.actualQuantity} onChange={(v) => setForm({ ...form, actualQuantity: v })} />
          <F label="Yield %" type="number" value={form.yieldPercent} onChange={(v) => setForm({ ...form, yieldPercent: v })} />
        </div>
      </Modal>

      <Modal open={!!trace} title="Batch traceability" onClose={() => setTrace(null)}>
        <pre className="max-h-96 overflow-auto rounded-lg bg-slate-900 p-3 text-xs text-slate-100">
          {JSON.stringify(trace, null, 2)}
        </pre>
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
