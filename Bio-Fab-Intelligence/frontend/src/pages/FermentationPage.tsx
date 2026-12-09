import { useState } from 'react';
import { Plus } from 'lucide-react';
import { useApi } from '../lib/hooks';
import { getErrorMessage, patch, post } from '../lib/api';
import { useAuth } from '../context/AuthContext';
import type { Bioreactor, FermentationRun, PageResponse } from '../lib/types';
import { Badge, Card, ErrorBanner, Modal, PageHeader, Pagination, Spinner, statusTone } from '../components/ui';
import { fmtDate, fmtNum, relId } from '../lib/format';

const statuses = ['PLANNED', 'INOCULATED', 'RUNNING', 'HARVESTED', 'COMPLETED', 'ABORTED'];
const empty = {
  runCode: '',
  bioreactorId: '',
  status: 'PLANNED',
  organism: '',
  medium: '',
  targetProduct: '',
  plannedDurationHours: '',
  initialVolumeLiters: '',
  notes: '',
};

export default function FermentationPage() {
  const { hasRole } = useAuth();
  const [page, setPage] = useState(0);
  const [statusFilter, setStatusFilter] = useState('');
  const { data, loading, error, reload } = useApi<PageResponse<FermentationRun>>('/fermentation', {
    page,
    size: 20,
    ...(statusFilter ? { status: statusFilter } : {}),
  });
  const bioreactors = useApi<Bioreactor[]>('/bioreactors');
  const [modal, setModal] = useState(false);
  const [form, setForm] = useState<Record<string, string>>({ ...empty });
  const [busy, setBusy] = useState(false);
  const [err, setErr] = useState<string | null>(null);
  const canEdit = hasRole('ADMIN', 'MANAGER', 'OPERATOR');

  const save = async () => {
    setBusy(true);
    setErr(null);
    const payload = {
      ...form,
      bioreactorId: Number(form.bioreactorId),
      plannedDurationHours: form.plannedDurationHours === '' ? null : Number(form.plannedDurationHours),
      initialVolumeLiters: form.initialVolumeLiters === '' ? null : Number(form.initialVolumeLiters),
      startTime: null,
    };
    try {
      await post<FermentationRun>('/fermentation', payload);
      setModal(false);
      await reload();
    } catch (e) {
      setErr(getErrorMessage(e));
    } finally {
      setBusy(false);
    }
  };

  const changeStatus = async (run: FermentationRun, status: string) => {
    try {
      await patch(`/fermentation/${run.id}/status?status=${status}`);
      await reload();
    } catch (e) {
      alert(getErrorMessage(e));
    }
  };

  const bioName = (id: number | null) => bioreactors.data?.find((b) => b.id === id)?.name ?? (id ? `#${id}` : '—');

  return (
    <div>
      <PageHeader
        title="Fermentation Runs"
        subtitle="Upstream fermentation execution and status."
        actions={
          canEdit && (
            <button className="btn-primary" onClick={() => { setForm({ ...empty, bioreactorId: bioreactors.data?.[0]?.id?.toString() ?? '' }); setErr(null); setModal(true); }}>
              <Plus className="h-4 w-4" /> New run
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
                    <th className="th">Run code</th>
                    <th className="th">Bioreactor</th>
                    <th className="th">Organism</th>
                    <th className="th">Status</th>
                    <th className="th">Planned (h)</th>
                    <th className="th">Started</th>
                    {canEdit && <th className="th text-right">Set status</th>}
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {data?.content.map((run) => (
                    <tr key={run.id}>
                      <td className="td font-mono text-xs">{run.runCode}</td>
                      <td className="td">{bioName(relId(run.bioreactor))}</td>
                      <td className="td">{run.organism || '—'}</td>
                      <td className="td">
                        <Badge tone={statusTone(run.status)}>{run.status}</Badge>
                      </td>
                      <td className="td">{fmtNum(run.plannedDurationHours, 0)}</td>
                      <td className="td text-xs">{fmtDate(run.startTime)}</td>
                      {canEdit && (
                        <td className="td text-right">
                          <select
                            className="input w-36 py-1 text-xs"
                            value={run.status}
                            onChange={(e) => changeStatus(run, e.target.value)}
                          >
                            {statuses.map((s) => (
                              <option key={s}>{s}</option>
                            ))}
                          </select>
                        </td>
                      )}
                    </tr>
                  ))}
                  {data?.content.length === 0 && (
                    <tr>
                      <td className="td text-slate-500" colSpan={7}>
                        No fermentation runs.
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
        title="New fermentation run"
        onClose={() => setModal(false)}
        footer={
          <>
            <button className="btn-secondary" onClick={() => setModal(false)}>
              Cancel
            </button>
            <button className="btn-primary" disabled={busy} onClick={save}>
              {busy ? 'Creating…' : 'Create run'}
            </button>
          </>
        }
      >
        {err && <ErrorBanner message={err} />}
        <div className="grid grid-cols-2 gap-3">
          <F label="Run code" value={form.runCode} onChange={(v) => setForm({ ...form, runCode: v })} />
          <div>
            <label className="label">Bioreactor</label>
            <select className="input" value={form.bioreactorId} onChange={(e) => setForm({ ...form, bioreactorId: e.target.value })}>
              <option value="">Select…</option>
              {bioreactors.data?.map((b) => (
                <option key={b.id} value={b.id}>
                  {b.name} ({b.code})
                </option>
              ))}
            </select>
          </div>
          <F label="Organism" value={form.organism} onChange={(v) => setForm({ ...form, organism: v })} />
          <F label="Medium" value={form.medium} onChange={(v) => setForm({ ...form, medium: v })} />
          <F label="Target product" value={form.targetProduct} onChange={(v) => setForm({ ...form, targetProduct: v })} />
          <F label="Planned duration (h)" type="number" value={form.plannedDurationHours} onChange={(v) => setForm({ ...form, plannedDurationHours: v })} />
          <F label="Initial volume (L)" type="number" value={form.initialVolumeLiters} onChange={(v) => setForm({ ...form, initialVolumeLiters: v })} />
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
