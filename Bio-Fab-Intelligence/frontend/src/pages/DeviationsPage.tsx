import { useState } from 'react';
import { Plus } from 'lucide-react';
import { useApi } from '../lib/hooks';
import { getErrorMessage, patch, post } from '../lib/api';
import { useAuth } from '../context/AuthContext';
import type { Bioreactor, DeviationSeverity, PageResponse, ProcessDeviation } from '../lib/types';
import { Badge, Card, ErrorBanner, Modal, PageHeader, Pagination, Spinner, statusTone } from '../components/ui';
import { fmtDate, fmtNum, relId } from '../lib/format';

const statuses = ['OPEN', 'INVESTIGATING', 'RESOLVED', 'CLOSED'];
const severities: DeviationSeverity[] = ['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'];

export default function DeviationsPage() {
  const { hasRole } = useAuth();
  const [page, setPage] = useState(0);
  const [statusFilter, setStatusFilter] = useState('');
  const summary = useApi<{ open: number; investigating: number; resolved: number; closed: number; total: number }>(
    '/deviations/summary'
  );
  const { data, loading, error, reload } = useApi<PageResponse<ProcessDeviation>>('/deviations', {
    page,
    size: 20,
    ...(statusFilter ? { status: statusFilter } : {}),
  });
  const bioreactors = useApi<Bioreactor[]>('/bioreactors');
  const [modal, setModal] = useState(false);
  const [form, setForm] = useState({
    title: '',
    description: '',
    parameterName: '',
    observedValue: '',
    expectedValue: '',
    severity: 'MEDIUM' as DeviationSeverity,
    bioreactorId: '',
  });
  const [busy, setBusy] = useState(false);
  const [err, setErr] = useState<string | null>(null);
  const canCreate = hasRole('ADMIN', 'MANAGER', 'OPERATOR', 'ANALYST');
  const canResolve = hasRole('ADMIN', 'MANAGER');

  const save = async () => {
    setBusy(true);
    setErr(null);
    const num = (v: string) => (v === '' ? null : Number(v));
    try {
      await post('/deviations', {
        title: form.title,
        description: form.description,
        parameterName: form.parameterName,
        observedValue: num(form.observedValue),
        expectedValue: num(form.expectedValue),
        severity: form.severity,
        bioreactorId: form.bioreactorId ? Number(form.bioreactorId) : null,
        status: 'OPEN',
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

  const resolve = async (d: ProcessDeviation) => {
    const action = prompt('Corrective action description:');
    if (!action) return;
    try {
      await patch(`/deviations/${d.id}/resolve?correctiveAction=${encodeURIComponent(action)}`);
      await reload();
      await summary.reload();
    } catch (e) {
      alert(getErrorMessage(e));
    }
  };

  const bioName = (id: number | null) => bioreactors.data?.find((b) => b.id === id)?.name ?? (id ? `#${id}` : '—');

  return (
    <div>
      <PageHeader
        title="Process Deviations"
        subtitle="Capture, track and resolve process deviations."
        actions={
          canCreate && (
            <button className="btn-primary" onClick={() => { setErr(null); setModal(true); }}>
              <Plus className="h-4 w-4" /> Report deviation
            </button>
          )
        }
      />
      {error && <ErrorBanner message={error} />}

      <div className="mb-4 grid grid-cols-2 gap-4 md:grid-cols-5">
        <Summary label="Open" value={summary.data?.open} tone="red" />
        <Summary label="Investigating" value={summary.data?.investigating} tone="amber" />
        <Summary label="Resolved" value={summary.data?.resolved} tone="green" />
        <Summary label="Closed" value={summary.data?.closed} tone="slate" />
        <Summary label="Total" value={summary.data?.total} tone="slate" />
      </div>

      <div className="mb-4">
        <select className="input w-52" value={statusFilter} onChange={(e) => { setStatusFilter(e.target.value); setPage(0); }}>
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
                    <th className="th">Code</th>
                    <th className="th">Title</th>
                    <th className="th">Bioreactor</th>
                    <th className="th">Severity</th>
                    <th className="th">Status</th>
                    <th className="th">Detected</th>
                    <th className="th text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {data?.content.map((d) => (
                    <tr key={d.id}>
                      <td className="td font-mono text-xs">{d.deviationCode}</td>
                      <td className="td">
                        <p className="font-medium text-slate-800">{d.title}</p>
                        {d.parameterName && (
                          <p className="text-xs text-slate-500">
                            {d.parameterName}: observed {fmtNum(d.observedValue, 2)} / expected {fmtNum(d.expectedValue, 2)}
                          </p>
                        )}
                      </td>
                      <td className="td">{bioName(relId(d.bioreactor))}</td>
                      <td className="td"><Badge tone={statusTone(d.severity)}>{d.severity}</Badge></td>
                      <td className="td"><Badge tone={statusTone(d.status)}>{d.status}</Badge></td>
                      <td className="td text-xs">{fmtDate(d.detectedAt)}</td>
                      <td className="td text-right">
                        {canResolve && d.status !== 'RESOLVED' && d.status !== 'CLOSED' && (
                          <button className="btn-secondary" onClick={() => resolve(d)}>
                            Resolve
                          </button>
                        )}
                      </td>
                    </tr>
                  ))}
                  {data?.content.length === 0 && (
                    <tr>
                      <td className="td text-slate-500" colSpan={7}>
                        No deviations.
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
        title="Report deviation"
        onClose={() => setModal(false)}
        footer={
          <>
            <button className="btn-secondary" onClick={() => setModal(false)}>Cancel</button>
            <button className="btn-primary" disabled={busy} onClick={save}>{busy ? 'Saving…' : 'Save'}</button>
          </>
        }
      >
        {err && <ErrorBanner message={err} />}
        <F label="Title" value={form.title} onChange={(v) => setForm({ ...form, title: v })} />
        <div className="grid grid-cols-2 gap-3">
          <F label="Parameter" value={form.parameterName} onChange={(v) => setForm({ ...form, parameterName: v })} />
          <div>
            <label className="label">Bioreactor</label>
            <select className="input" value={form.bioreactorId} onChange={(e) => setForm({ ...form, bioreactorId: e.target.value })}>
              <option value="">None</option>
              {bioreactors.data?.map((b) => (
                <option key={b.id} value={b.id}>
                  {b.name}
                </option>
              ))}
            </select>
          </div>
          <F label="Observed value" type="number" value={form.observedValue} onChange={(v) => setForm({ ...form, observedValue: v })} />
          <F label="Expected value" type="number" value={form.expectedValue} onChange={(v) => setForm({ ...form, expectedValue: v })} />
          <div>
            <label className="label">Severity</label>
            <select className="input" value={form.severity} onChange={(e) => setForm({ ...form, severity: e.target.value as DeviationSeverity })}>
              {severities.map((s) => (
                <option key={s}>{s}</option>
              ))}
            </select>
          </div>
        </div>
        <div>
          <label className="label">Description</label>
          <textarea className="input" rows={3} value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} />
        </div>
      </Modal>
    </div>
  );
}

function Summary({ label, value, tone }: { label: string; value?: number; tone: 'red' | 'amber' | 'green' | 'slate' }) {
  const colors = { red: 'text-rose-600', amber: 'text-amber-600', green: 'text-emerald-600', slate: 'text-slate-700' };
  return (
    <Card className="p-4">
      <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">{label}</p>
      <p className={`mt-1 text-2xl font-bold ${colors[tone]}`}>{value ?? '—'}</p>
    </Card>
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
